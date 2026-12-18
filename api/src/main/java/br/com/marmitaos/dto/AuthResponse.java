package br.com.marmitaos.dto;

import br.com.marmitaos.domain.Usuario;

public record AuthResponse(
        String token,
        String nome,
        String email
) {

    public static AuthResponse from(Usuario usuario, String token) {
        return new AuthResponse(token, usuario.getNome(), usuario.getEmail());
    }
}
