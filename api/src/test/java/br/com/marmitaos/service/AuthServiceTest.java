package br.com.marmitaos.service;

import br.com.marmitaos.domain.Usuario;
import br.com.marmitaos.dto.AuthResponse;
import br.com.marmitaos.dto.LoginRequest;
import br.com.marmitaos.dto.RegisterRequest;
import br.com.marmitaos.exception.GlobalExceptionHandler;
import br.com.marmitaos.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService service;

    @Test
    void registrarDeveNormalizarEmailSalvarSenhaComHashBCryptENaoTextoPuro() {
        PasswordEncoder bcryptReal = new BCryptPasswordEncoder();
        AuthService serviceComBcrypt = new AuthService(usuarioService, bcryptReal, jwtService);

        RegisterRequest request = new RegisterRequest("  Caio  ", "  Caio@Example.COM ", "senha12345");
        when(usuarioService.existePorEmail("caio@example.com")).thenReturn(false);
        when(usuarioService.salvar(any(Usuario.class))).thenAnswer(inv -> {
            Usuario usuario = inv.getArgument(0);
            usuario.setId(10L);
            return usuario;
        });
        when(jwtService.gerarToken("caio@example.com")).thenReturn("token-jwt");

        AuthResponse resposta = serviceComBcrypt.registrar(request);

        assertThat(resposta.token()).isEqualTo("token-jwt");
        assertThat(resposta.nome()).isEqualTo("Caio");
        assertThat(resposta.email()).isEqualTo("caio@example.com");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioService).salvar(captor.capture());
        Usuario salvo = captor.getValue();
        assertThat(salvo.getNome()).isEqualTo("Caio");
        assertThat(salvo.getEmail()).isEqualTo("caio@example.com");
        assertThat(salvo.getRole()).isEqualTo("ROLE_USER");
        assertThat(salvo.getSenha()).isNotEqualTo("senha12345");
        assertThat(salvo.getSenha()).startsWith("$2a$");
        assertThat(bcryptReal.matches("senha12345", salvo.getSenha())).isTrue();
    }

    @Test
    void registrarDeveLancarRegraNegocio422QuandoEmailJaCadastrado() {
        RegisterRequest request = new RegisterRequest("Caio", "caio@example.com", "senha12345");
        when(usuarioService.existePorEmail("caio@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.registrar(request))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("E-mail já cadastrado");

        verify(usuarioService, never()).salvar(any());
        verify(jwtService, never()).gerarToken(any());

        ResponseEntity<br.com.marmitaos.exception.ErroResponse> resposta =
                new GlobalExceptionHandler().handleRegraNegocio(new RegraNegocioException("E-mail já cadastrado"));
        assertThat(resposta.getStatusCode().value()).isEqualTo(422);
    }

    @Test
    void loginDeveRetornarTokenQuandoCredenciaisValidas() {
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nome("Caio")
                .email("caio@example.com")
                .senha("$2a$10$hash")
                .role("ROLE_USER")
                .build();
        LoginRequest request = new LoginRequest("  CAIO@example.com ", "senha12345");
        when(usuarioService.buscarPorEmail("caio@example.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senha12345", "$2a$10$hash")).thenReturn(true);
        when(jwtService.gerarToken("caio@example.com")).thenReturn("token-jwt");

        AuthResponse resposta = service.login(request);

        assertThat(resposta.token()).isEqualTo("token-jwt");
        assertThat(resposta.nome()).isEqualTo("Caio");
        assertThat(resposta.email()).isEqualTo("caio@example.com");
    }

    @Test
    void loginDeveLancarBadCredentials401QuandoEmailNaoExiste() {
        LoginRequest request = new LoginRequest("naoexiste@example.com", "senha12345");
        when(usuarioService.buscarPorEmail("naoexiste@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("E-mail ou senha inválidos");

        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtService, never()).gerarToken(any());

        ResponseEntity<br.com.marmitaos.exception.ErroResponse> resposta =
                new GlobalExceptionHandler().handleBadCredentials(
                        new BadCredentialsException("E-mail ou senha inválidos"));
        assertThat(resposta.getStatusCode().value()).isEqualTo(401);
        assertThat(resposta.getBody().mensagem()).isEqualTo("E-mail ou senha inválidos");
    }

    @Test
    void loginDeveLancarBadCredentials401QuandoSenhaIncorreta() {
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nome("Caio")
                .email("caio@example.com")
                .senha("$2a$10$hash")
                .role("ROLE_USER")
                .build();
        LoginRequest request = new LoginRequest("caio@example.com", "senha-errada");
        when(usuarioService.buscarPorEmail("caio@example.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senha-errada", "$2a$10$hash")).thenReturn(false);

        assertThatThrownBy(() -> service.login(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("E-mail ou senha inválidos");

        verify(jwtService, never()).gerarToken(any());
    }

    @Test
    void tratarViolacaoDeIntegridadeDeveRetornar409SemVazarDetalhesDoBanco() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "duplicate key value violates unique constraint \"uk_usuarios_email\" SQL [insert into usuarios ...]");

        ResponseEntity<br.com.marmitaos.exception.ErroResponse> resposta =
                new GlobalExceptionHandler().handleIntegridade(ex);

        assertThat(resposta.getStatusCode().value()).isEqualTo(409);
        assertThat(resposta.getBody().mensagem())
                .doesNotContain("uk_usuarios_email")
                .doesNotContain("usuarios")
                .doesNotContain("insert");
    }
}
