package br.com.marmitaos.service;

import br.com.marmitaos.domain.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resolve o usuário autenticado da requisição corrente (via e-mail no SecurityContext).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioAutenticadoProvider {

    private final UsuarioService usuarioService;

    public Usuario obter() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || "anonymousUser".equals(authentication.getName())) {
            throw new IllegalStateException("Usuário não autenticado");
        }
        return usuarioService.buscarPorEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Usuário autenticado não encontrado"));
    }

    public Long obterId() {
        return obter().getId();
    }
}
