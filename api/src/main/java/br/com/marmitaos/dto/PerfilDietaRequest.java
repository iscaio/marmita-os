package br.com.marmitaos.dto;

import br.com.marmitaos.domain.ObjetivoDieta;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PerfilDietaRequest(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 120, message = "O nome pode ter no máximo 120 caracteres")
        String nome,

        @NotNull(message = "O objetivo é obrigatório")
        ObjetivoDieta objetivo,

        @NotNull(message = "As calorias diárias são obrigatórias")
        @Min(value = 1, message = "As calorias diárias devem ser positivas")
        @Max(value = 20_000, message = "As calorias diárias não podem ser tão altas")
        Integer caloriasDiarias,

        @NotNull(message = "As proteínas diárias são obrigatórias")
        @Min(value = 0, message = "As proteínas diárias não podem ser negativas")
        @Max(value = 2_000, message = "As proteínas diárias não podem ser tão altas")
        Integer proteinasDiarias,

        @NotNull(message = "As refeições por dia são obrigatórias")
        @Min(value = 1, message = "Informe ao menos 1 refeição por dia")
        @Max(value = 20, message = "Informe no máximo 20 refeições por dia")
        Integer refeicoesPorDia,

        @Size(max = 1000, message = "As observações podem ter no máximo 1000 caracteres")
        String observacoes
) {
}
