package br.com.marmitaos.service;

import br.com.marmitaos.domain.Ingrediente;
import br.com.marmitaos.domain.Receita;
import br.com.marmitaos.dto.PerfilDietaResponse;
import br.com.marmitaos.dto.SugestaoReceitaResponse;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Fallback local (RAG simples): cruza despensa, receitas cadastradas e perfil de dieta,
 * ordena por aderência e devolve até 5 sugestões sem depender de serviços externos.
 */
@Component
public class SugestaoLocalRanker {

    private static final String ORIGEM_LOCAL = "LOCAL";
    private static final int LIMITE_SUGESTOES = 5;

    public List<SugestaoReceitaResponse> gerar(String preferencia,
                                               List<Ingrediente> despensa,
                                               List<Receita> receitas,
                                               PerfilDietaResponse perfil) {
        if (receitas.isEmpty()) {
            return List.of();
        }

        Set<String> termosDespensa = despensa.stream()
                .map(Ingrediente::getNome)
                .map(this::normalizar)
                .filter(nome -> !nome.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        double caloriasPorRefeicao = perfil.caloriasPorRefeicao() != null
                ? perfil.caloriasPorRefeicao()
                : (double) perfil.caloriasDiarias() / perfil.refeicoesPorDia();
        double proteinasPorRefeicao = perfil.proteinasPorRefeicao() != null
                ? perfil.proteinasPorRefeicao()
                : (double) perfil.proteinasDiarias() / perfil.refeicoesPorDia();
        String preferenciaNormalizada = normalizar(preferencia);

        return receitas.stream()
                .map(receita -> montarSugestaoLocal(receita, termosDespensa, perfil,
                        caloriasPorRefeicao, proteinasPorRefeicao))
                .sorted(Comparator
                        .comparing((SugestaoReceitaResponse s) -> !s.cabeNaDieta())
                        .thenComparingInt(s -> s.ingredientesFaltantes().size())
                        .thenComparing(s -> preferenciaNormalizada.isEmpty()
                                || !normalizar(s.nome()).contains(preferenciaNormalizada))
                        .thenComparing(s -> -(s.proteina() == null ? 0.0 : s.proteina())))
                .limit(LIMITE_SUGESTOES)
                .toList();
    }

    private SugestaoReceitaResponse montarSugestaoLocal(Receita receita,
                                                        Set<String> termosDespensa,
                                                        PerfilDietaResponse perfil,
                                                        double caloriasPorRefeicao,
                                                        double proteinasPorRefeicao) {
        int rendimento = receita.getRendimento() == null || receita.getRendimento() <= 0 ? 1 : receita.getRendimento();
        double kcalPorcao = receita.getKcal() / rendimento;
        double proteinaPorcao = receita.getProteina() / rendimento;

        List<String> faltantes = receita.getIngredientes() == null ? List.of()
                : receita.getIngredientes().stream()
                .filter(ingrediente -> !estaNaDespensa(ingrediente, termosDespensa))
                .toList();

        boolean cabeNaDieta = kcalPorcao <= caloriasPorRefeicao
                && proteinaPorcao >= proteinasPorRefeicao * 0.6;

        String justificativa = construirJustificativa(
                cabeNaDieta, kcalPorcao, proteinaPorcao, caloriasPorRefeicao, proteinasPorRefeicao,
                perfil.objetivo().name());

        return new SugestaoReceitaResponse(
                receita.getNome(),
                ORIGEM_LOCAL,
                receita.getKcal(),
                receita.getProteina(),
                receita.getRendimento(),
                cabeNaDieta,
                justificativa,
                faltantes,
                receita.getModoPreparo()
        );
    }

    private String construirJustificativa(boolean cabeNaDieta,
                                          double kcalPorcao,
                                          double proteinaPorcao,
                                          double caloriasPorRefeicao,
                                          double proteinasPorRefeicao,
                                          String objetivo) {
        String base = "Porção de %.0f kcal e %.1f g de proteína (meta: %.0f kcal e %.0f g por refeição, objetivo %s). "
                .formatted(kcalPorcao, proteinaPorcao, caloriasPorRefeicao, proteinasPorRefeicao, objetivo);
        if (cabeNaDieta) {
            return base + "Encaixa-se na sua meta diária.";
        }
        List<String> motivos = new ArrayList<>();
        if (kcalPorcao > caloriasPorRefeicao) {
            motivos.add("excede a meta calórica por refeição");
        }
        if (proteinaPorcao < proteinasPorRefeicao * 0.6) {
            motivos.add("tem pouca proteína para a sua meta");
        }
        return base + "Não cabe na dieta: " + String.join(" e ", motivos) + ".";
    }

    private boolean estaNaDespensa(String nomeIngrediente, Set<String> termosDespensa) {
        String ingrediente = normalizar(nomeIngrediente);
        if (ingrediente.isBlank()) {
            return true;
        }
        return termosDespensa.stream().anyMatch(termo ->
                termo.contains(ingrediente) || ingrediente.contains(termo));
    }

    private String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }
}
