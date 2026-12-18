package br.com.marmitaos.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SEGREDO = "chave-de-teste-com-pelo-menos-32-caracteres-ok";

    @Test
    void deveGerarExtrairEValidarToken() {
        JwtService service = new JwtService(SEGREDO, 60_000L);

        String token = service.gerarToken("caio@example.com");

        assertThat(token).isNotBlank();
        assertThat(token.split("\\.")).hasSize(3);
        assertThat(service.tokenValido(token)).isTrue();
        assertThat(service.extrairEmail(token)).isEqualTo("caio@example.com");
    }

    @Test
    void tokenComAssinaturaDeOutroSegredoDeveSerInvalido() {
        JwtService emissor = new JwtService(SEGREDO, 60_000L);
        JwtService validador = new JwtService("outra-chave-de-teste-com-pelo-menos-32-caracteres", 60_000L);

        String token = emissor.gerarToken("caio@example.com");

        assertThat(validador.tokenValido(token)).isFalse();
    }

    @Test
    void tokenAdulteradoDeveSerInvalido() {
        JwtService service = new JwtService(SEGREDO, 60_000L);
        String token = service.gerarToken("caio@example.com");
        String[] partes = token.split("\\.");
        String payloadAdulterado = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
                new String(java.util.Base64.getUrlDecoder().decode(partes[1]))
                        .replace("caio@example.com", "admin@example.com")
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String adulterado = partes[0] + "." + payloadAdulterado + "." + partes[2];

        assertThat(service.tokenValido(adulterado)).isFalse();

        String assinaturaAlterada = partes[0] + "." + partes[1] + "." + partes[2].substring(0, partes[2].length() - 2) + "AA";
        assertThat(service.tokenValido(assinaturaAlterada)).isFalse();
    }

    @Test
    void tokenMalformadoDeveSerInvalido() {
        JwtService service = new JwtService(SEGREDO, 60_000L);

        assertThat(service.tokenValido("token-invalido")).isFalse();
        assertThat(service.tokenValido("")).isFalse();
    }

    @Test
    void tokenExpiradoDeveSerInvalido() {
        JwtService service = new JwtService(SEGREDO, -60_000L);

        String token = service.gerarToken("caio@example.com");

        assertThat(service.tokenValido(token)).isFalse();
    }

    @Test
    void segredoMenorQue32BytesDeveFalharNaInicializacao() {
        assertThatThrownBy(() -> new JwtService("curto", 60_000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("jwt.secret");
    }
}
