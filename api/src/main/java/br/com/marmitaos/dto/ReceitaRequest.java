package br.com.marmitaos.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ReceitaRequest(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 120, message = "O nome pode ter no máximo 120 caracteres")
        String nome,

        @NotEmpty(message = "Informe ao menos um ingrediente")
        @Size(max = 50, message = "A receita pode ter no máximo 50 ingredientes")
        List<@NotBlank(message = "O ingrediente não pode ser vazio")
             @Size(max = 120, message = "O ingrediente pode ter no máximo 120 caracteres") String> ingredientes,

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

        @NotNull(message = "O rendimento é obrigatório")
        @Min(value = 1, message = "O rendimento deve ser de pelo menos 1 porção")
        @Max(value = 100, message = "O rendimento não pode ser tão alto")
        Integer rendimento,

        @NotBlank(message = "O modo de preparo é obrigatório")
        @Size(max = 2000, message = "O modo de preparo pode ter no máximo 2000 caracteres")
        String modoPreparo
) {
}
