package br.com.marmitaos.controller;

import br.com.marmitaos.exception.ErroResponse;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ApiErrorControllerTest {

    private final ApiErrorController controller = new ApiErrorController();

    @Test
    void acessoDiretoSemStatusDeErroDeveResponder404Padronizado() {
        ResponseEntity<ErroResponse> resposta = controller.tratarErro(new MockHttpServletRequest());

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(resposta.getBody()).isNotNull();
        assertThat(resposta.getBody().status()).isEqualTo(404);
        assertThat(resposta.getBody().erro()).isEqualTo("Recurso não encontrado");
    }

    @Test
    void erro500DeveResponderMensagemGenericaSemDetalhes() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 500);

        ResponseEntity<ErroResponse> resposta = controller.tratarErro(request);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(resposta.getBody()).isNotNull();
        assertThat(resposta.getBody().status()).isEqualTo(500);
        assertThat(resposta.getBody().mensagem()).isEqualTo("Ocorreu um erro inesperado no servidor");
    }

    @Test
    void erro404DeveResponderNoContratoErroResponse() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, "404");

        ResponseEntity<ErroResponse> resposta = controller.tratarErro(request);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(resposta.getBody()).isNotNull();
        assertThat(resposta.getBody().erro()).isEqualTo("Recurso não encontrado");
    }

    @Test
    void erro405DeveResponderNoContratoErroResponse() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 405);

        ResponseEntity<ErroResponse> resposta = controller.tratarErro(request);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(resposta.getBody()).isNotNull();
        assertThat(resposta.getBody().erro()).isEqualTo("Método não permitido");
    }
}
