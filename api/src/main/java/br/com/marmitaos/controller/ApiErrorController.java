package br.com.marmitaos.controller;

import br.com.marmitaos.exception.ErroResponse;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Substitui o {@code BasicErrorController} para que erros fora do MVC (e o acesso direto a {@code /error})
 * também respondam no contrato padronizado {@link ErroResponse}, sem stacktrace ou detalhes internos.
 */
@RestController
@Slf4j
public class ApiErrorController implements ErrorController {

    @RequestMapping("/error")
    public ResponseEntity<ErroResponse> tratarErro(HttpServletRequest request) {
        Integer statusErro = extrairStatus(request);
        if (statusErro == null) {
            return corpo(HttpStatus.NOT_FOUND, "Recurso não encontrado", "O recurso solicitado não existe");
        }

        HttpStatus status = HttpStatus.resolve(statusErro);
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }

        if (status.is5xxServerError()) {
            log.error("Erro interno encaminhado para /error com status {}", statusErro);
            return corpo(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
                    "Ocorreu um erro inesperado no servidor");
        }

        return switch (status) {
            case BAD_REQUEST -> corpo(HttpStatus.BAD_REQUEST, "Requisição inválida",
                    "Dados inválidos na requisição");
            case UNAUTHORIZED -> corpo(HttpStatus.UNAUTHORIZED, "Não autenticado",
                    "Autenticação necessária. Informe um token Bearer válido.");
            case FORBIDDEN -> corpo(HttpStatus.FORBIDDEN, "Acesso negado",
                    "Você não tem permissão para acessar este recurso.");
            case NOT_FOUND -> corpo(HttpStatus.NOT_FOUND, "Recurso não encontrado",
                    "O recurso solicitado não existe");
            case METHOD_NOT_ALLOWED -> corpo(HttpStatus.METHOD_NOT_ALLOWED, "Método não permitido",
                    "O método HTTP não é suportado para este recurso");
            case UNSUPPORTED_MEDIA_TYPE -> corpo(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de mídia não suportado",
                    "O Content-Type da requisição não é suportado. Use application/json.");
            default -> corpo(status, status.getReasonPhrase(), "Não foi possível processar a requisição");
        };
    }

    private ResponseEntity<ErroResponse> corpo(HttpStatus status, String erro, String mensagem) {
        return ResponseEntity.status(status).body(ErroResponse.of(status.value(), erro, mensagem));
    }

    private Integer extrairStatus(HttpServletRequest request) {
        Object atributo = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        if (atributo instanceof Integer status) {
            return status;
        }
        if (atributo instanceof String texto) {
            try {
                return Integer.parseInt(texto);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
