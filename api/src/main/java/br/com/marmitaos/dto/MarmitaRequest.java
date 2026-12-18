package br.com.marmitaos.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record MarmitaRequest(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 120, message = "O nome pode ter no máximo 120 caracteres")
        String nome,

        @NotBlank(message = "A categoria é obrigatória")
        @Size(max = 50, message = "A categoria pode ter no máximo 50 caracteres")
        String categoria,

        @NotNull(message = "A quantidade é obrigatória")
        @Min(value = 0, message = "A quantidade não pode ser negativa")
        @Max(value = 1_000_000, message = "A quantidade não pode ser tão alta")
        Integer quantidade,

        @NotNull(message = "As kcal são obrigatórias")
        @PositiveOrZero(message = "As kcal não podem ser negativas")
        @Max(value = 20_000, message = "As kcal não podem ser tão altas")
        @Digits(integer = 5, fraction = 2, message = "As kcal devem ter no máximo 5 dígitos inteiros e 2 decimais")
        Double kcal,

        @NotNull(message = "A proteína é obrigatória")
        @PositiveOrZero(message = "A proteína não pode ser negativa")
        @Max(value = 2_000, message = "A proteína não pode ser tão alta")
        @Digits(integer = 5, fraction = 2, message = "A proteína deve ter no máximo 5 dígitos inteiros e 2 decimais")
        Double proteina,

        @NotNull(message = "A data de preparo é obrigatória")
        LocalDate dataPreparo,

        @NotNull(message = "A validade em dias é obrigatória")
        @Min(value = 1, message = "A validade deve ser de pelo menos 1 dia")
        @Max(value = 3_650, message = "A validade não pode ter mais de 10 anos")
        Integer validadeDias
) {
}
