package br.com.marmitaos.exception;

import java.time.LocalDateTime;
import java.util.List;

public record ErroResponse(
        int status,
        String erro,
        String mensagem,
        List<String> detalhes,
        LocalDateTime timestamp
) {

    public static ErroResponse of(int status, String erro, String mensagem) {
        return new ErroResponse(status, erro, mensagem, List.of(), LocalDateTime.now());
    }

    public static ErroResponse of(int status, String erro, String mensagem, List<String> detalhes) {
        return new ErroResponse(status, erro, mensagem, detalhes == null ? List.of() : detalhes, LocalDateTime.now());
    }
}
