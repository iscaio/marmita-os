package br.com.marmitaos.dto;

import jakarta.validation.constraints.Size;

public record SugestaoIaRequest(
        @Size(max = 500, message = "A preferência pode ter no máximo 500 caracteres")
        String preferencia
) {
}
