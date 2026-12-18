package br.com.marmitaos.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    private final RateLimitFilter filter = new RateLimitFilter(new ObjectMapper().findAndRegisterModules());

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void devePermitirAteCincoRequisicoesEPriorizarUsuarioAutenticado() throws Exception {
        autenticar("a@teste.com");

        for (int i = 0; i < 5; i++) {
            MockHttpServletResponse resposta = executar();
            assertThat(resposta.getStatus()).isEqualTo(HttpStatus.OK.value());
        }

        MockHttpServletResponse bloqueada = executar();
        assertThat(bloqueada.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
        assertThat(bloqueada.getHeader(HttpHeaders.RETRY_AFTER)).isNotNull();
        assertThat(bloqueada.getContentAsString()).contains("Muitas requisições");
    }

    @Test
    void deveIsolarLimitePorUsuario() throws Exception {
        autenticar("a@teste.com");
        for (int i = 0; i < 6; i++) {
            executar();
        }

        autenticar("b@teste.com");
        assertThat(executar().getStatus()).isEqualTo(HttpStatus.OK.value());
    }

    @Test
    void deveLimparBaldesExpiradosPeriodicamente() throws Exception {
        autenticar("expirado@teste.com");
        executar();

        java.lang.reflect.Field campoBaldes = RateLimitFilter.class.getDeclaredField("baldes");
        campoBaldes.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<String, Object> baldes = (java.util.Map<String, Object>) campoBaldes.get(filter);
        assertThat(baldes).hasSize(1);

        // Envelhece a janela do balde além de JANELA_MILLIS.
        Object balde = baldes.get("user:expirado@teste.com");
        java.lang.reflect.Field campoInicio = balde.getClass().getDeclaredField("inicioJanela");
        campoInicio.setAccessible(true);
        campoInicio.setLong(balde, System.currentTimeMillis() - 120_000L);

        // Após o intervalo de limpeza, o balde expirado é removido.
        autenticar("outro@teste.com");
        for (int i = 0; i < 100; i++) {
            executar();
        }

        assertThat(baldes).doesNotContainKey("user:expirado@teste.com");
    }

    @Test
    void naoDeveAplicarLimiteEmOutrasRotas() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/marmitas");
        MockHttpServletResponse response = new MockHttpServletResponse();
        for (int i = 0; i < 10; i++) {
            filter.doFilter(request, response, new MockFilterChain());
        }
        assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
    }

    private void autenticar(String email) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, null, List.of()));
    }

    private MockHttpServletResponse executar() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/ia/sugerir");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
