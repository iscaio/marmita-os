package br.com.marmitaos.service;

import br.com.marmitaos.domain.Ingrediente;
import br.com.marmitaos.domain.Receita;
import br.com.marmitaos.dto.PerfilDietaResponse;
import br.com.marmitaos.dto.SugestaoIaRequest;
import br.com.marmitaos.dto.SugestaoReceitaResponse;
import br.com.marmitaos.exception.RegraNegocioException;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;

import java.util.List;

/**
 * Orquestra a sugestão de receitas: busca os dados do usuário autenticado,
 * tenta o Gemini e, em caso de indisponibilidade ou resposta inválida,
 * usa o fallback local.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class IaService {

    private static final int MAX_PREFERENCIA = 500;

    private final IngredienteService ingredienteService;
    private final ReceitaService receitaService;
    private final PerfilDietaService perfilDietaService;
    private final GeminiSugestaoClient geminiSugestaoClient;
    private final SugestaoLocalRanker sugestaoLocalRanker;

    public List<SugestaoReceitaResponse> sugerir(SugestaoIaRequest request) {
        String preferencia = request == null || request.preferencia() == null
                ? "" : sanitizarPreferencia(request.preferencia());

        List<Ingrediente> despensa = ingredienteService.listarEntidades();
        List<Receita> receitas = receitaService.listarEntidades();
        PerfilDietaResponse perfil = perfilDietaService.obterAtual();

        if (geminiSugestaoClient.temApiKey()) {
            try {
                List<SugestaoReceitaResponse> sugestoes = geminiSugestaoClient
                        .gerar(preferencia, despensa, receitas, perfil);
                if (!sugestoes.isEmpty()) {
                    return sugestoes;
                }
                log.warn("Gemini não retornou sugestões válidas; usando fallback local.");
            } catch (RestClientException | JsonProcessingException | RegraNegocioException ex) {
                log.warn("Falha ao consultar o Gemini; usando fallback local.", ex);
            }
        }

        return sugestaoLocalRanker.gerar(preferencia, despensa, receitas, perfil);
    }

    /**
     * Mantém apenas letras, números, espaços e pontuação simples, e limita o tamanho
     * da preferência antes de usá-la no prompt ou no fallback local.
     */
    private String sanitizarPreferencia(String preferencia) {
        String limpa = preferencia
                .replaceAll("[^\\p{L}\\p{N} ,.\\-]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (limpa.length() > MAX_PREFERENCIA) {
            limpa = limpa.substring(0, MAX_PREFERENCIA).trim();
        }
        return limpa;
    }
}
