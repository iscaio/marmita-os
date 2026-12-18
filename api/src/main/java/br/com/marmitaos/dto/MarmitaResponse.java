package br.com.marmitaos.dto;

import br.com.marmitaos.domain.Marmita;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record MarmitaResponse(
        Long id,
        String nome,
        String categoria,
        Integer quantidade,
        Double kcal,
        Double proteina,
        LocalDate dataPreparo,
        Integer validadeDias,
        LocalDate dataValidade,
        long diasParaVencer,
        boolean estoqueBaixo,
        boolean pertoDeVencer
) {

    public static MarmitaResponse from(Marmita marmita, LocalDate referencia) {
        LocalDate dataValidade = marmita.getDataPreparo().plusDays(marmita.getValidadeDias());
        long diasParaVencer = ChronoUnit.DAYS.between(referencia, dataValidade);
        return new MarmitaResponse(
                marmita.getId(),
                marmita.getNome(),
                marmita.getCategoria(),
                marmita.getQuantidade(),
                marmita.getKcal(),
                marmita.getProteina(),
                marmita.getDataPreparo(),
                marmita.getValidadeDias(),
                dataValidade,
                diasParaVencer,
                marmita.getQuantidade() <= 2,
                diasParaVencer <= 3
        );
    }
}
