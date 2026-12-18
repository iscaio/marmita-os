package br.com.marmitaos.dto;

import br.com.marmitaos.domain.Receita;

import java.util.List;

public record ReceitaResponse(
        Long id,
        String nome,
        List<String> ingredientes,
        Double kcal,
        Double proteina,
        Integer rendimento,
        String modoPreparo
) {

    public static ReceitaResponse from(Receita receita) {
        return new ReceitaResponse(
                receita.getId(),
                receita.getNome(),
                receita.getIngredientes() == null ? List.of() : List.copyOf(receita.getIngredientes()),
                receita.getKcal(),
                receita.getProteina(),
                receita.getRendimento(),
                receita.getModoPreparo()
        );
    }
}
