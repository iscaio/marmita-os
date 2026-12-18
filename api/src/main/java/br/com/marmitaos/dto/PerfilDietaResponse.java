package br.com.marmitaos.dto;

import br.com.marmitaos.domain.ObjetivoDieta;
import br.com.marmitaos.domain.PerfilDieta;

public record PerfilDietaResponse(
        Long id,
        String nome,
        ObjetivoDieta objetivo,
        Integer caloriasDiarias,
        Integer proteinasDiarias,
        Integer refeicoesPorDia,
        Double caloriasPorRefeicao,
        Double proteinasPorRefeicao,
        String observacoes
) {

    public static PerfilDietaResponse from(PerfilDieta perfil) {
        double caloriasPorRefeicao = (double) perfil.getCaloriasDiarias() / perfil.getRefeicoesPorDia();
        double proteinasPorRefeicao = (double) perfil.getProteinasDiarias() / perfil.getRefeicoesPorDia();
        return new PerfilDietaResponse(
                perfil.getId(),
                perfil.getNome(),
                perfil.getObjetivo(),
                perfil.getCaloriasDiarias(),
                perfil.getProteinasDiarias(),
                perfil.getRefeicoesPorDia(),
                Math.round(caloriasPorRefeicao * 10.0) / 10.0,
                Math.round(proteinasPorRefeicao * 10.0) / 10.0,
                perfil.getObservacoes()
        );
    }
}
