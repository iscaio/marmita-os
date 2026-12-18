package br.com.marmitaos.dto;

import br.com.marmitaos.domain.CategoriaIngrediente;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record IngredienteRequest(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 120, message = "O nome pode ter no máximo 120 caracteres")
        String nome,

        @NotNull(message = "A categoria é obrigatória")
        CategoriaIngrediente categoria,

        @NotNull(message = "A quantidade é obrigatória")
        @Min(value = 0, message = "A quantidade não pode ser negativa")
        @Max(value = 1_000_000, message = "A quantidade não pode ser tão alta")
        Integer quantidade,

        @NotBlank(message = "A unidade é obrigatória")
        @Size(max = 50, message = "A unidade pode ter no máximo 50 caracteres")
        String unidade
) {
}
