package br.com.marmitaos.dto;

import java.util.List;

public record SugestaoReceitaResponse(
        String nome,
        String origem,
        Double kcal,
        Double proteina,
        Integer rendimento,
        boolean cabeNaDieta,
        String justificativaDieta,
        List<String> ingredientesFaltantes,
        String modoPreparo
) {
}
