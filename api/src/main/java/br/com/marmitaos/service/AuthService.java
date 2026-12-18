package br.com.marmitaos.service;

import br.com.marmitaos.domain.Usuario;
import br.com.marmitaos.dto.AuthResponse;
import br.com.marmitaos.dto.LoginRequest;
import br.com.marmitaos.dto.RegisterRequest;
import br.com.marmitaos.exception.RegraNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private static final String ROLE_PADRAO = "ROLE_USER";
    private static final String MENSAGEM_CREDENCIAIS_INVALIDAS = "E-mail ou senha inválidos";

    private final UsuarioService usuarioService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse registrar(RegisterRequest request) {
        String email = normalizarEmail(request.email());
        if (usuarioService.existePorEmail(email)) {
            throw new RegraNegocioException("E-mail já cadastrado");
        }

        Usuario usuario = Usuario.builder()
                .nome(request.nome().trim())
                .email(email)
                .senha(passwordEncoder.encode(request.senha()))
                .role(ROLE_PADRAO)
                .build();

        Usuario salvo = usuarioService.salvar(usuario);
        String token = jwtService.gerarToken(salvo.getEmail());
        return AuthResponse.from(salvo, token);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = normalizarEmail(request.email());
        Usuario usuario = usuarioService.buscarPorEmail(email)
                .orElseThrow(() -> new BadCredentialsException(MENSAGEM_CREDENCIAIS_INVALIDAS));

        if (!passwordEncoder.matches(request.senha(), usuario.getSenha())) {
            throw new BadCredentialsException(MENSAGEM_CREDENCIAIS_INVALIDAS);
        }

        String token = jwtService.gerarToken(usuario.getEmail());
        return AuthResponse.from(usuario, token);
    }

    private String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
