package br.com.marmitaos.config;

import br.com.marmitaos.exception.ErroResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Rate limit em memória (contador de janela fixa) por usuário autenticado (fallback: IP).
 * Deve ser registrado APÓS o {@link JwtAuthenticationFilter}.
 */
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int CAPACIDADE = 5;
    private static final long JANELA_MILLIS = 60_000L;
    private static final int INTERVALO_LIMPEZA_REQUISICOES = 100;

    private final ObjectMapper objectMapper;
    private final Map<String, Balde> baldes = new ConcurrentHashMap<>();
    private final AtomicInteger requisicoesDesdeLimpeza = new AtomicInteger(0);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"/api/ia/sugerir".equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String chave = chaveDoCliente(request);

        long agora = System.currentTimeMillis();
        limparBaldesExpiradosPeriodicamente(agora);
        Balde balde = baldes.computeIfAbsent(chave, k -> new Balde(agora));

        synchronized (balde) {
            long decorrido = agora - balde.inicioJanela;
            if (decorrido >= JANELA_MILLIS) {
                balde.inicioJanela = agora;
                balde.contador = 0;
            }
            if (balde.contador >= CAPACIDADE) {
                long restanteMillis = JANELA_MILLIS - (agora - balde.inicioJanela);
                long retryAfter = Math.max(1, (restanteMillis + 999) / 1000);
                response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfter));
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                ErroResponse corpo = ErroResponse.of(
                        HttpStatus.TOO_MANY_REQUESTS.value(),
                        "Muitas requisições",
                        "Limite de sugestões de IA atingido. Tente novamente em instantes.");
                objectMapper.writeValue(response.getWriter(), corpo);
                return;
            }
            balde.contador++;
        }

        filterChain.doFilter(request, response);
    }

    private void limparBaldesExpiradosPeriodicamente(long agora) {
        if (requisicoesDesdeLimpeza.incrementAndGet() >= INTERVALO_LIMPEZA_REQUISICOES) {
            requisicoesDesdeLimpeza.set(0);
            baldes.entrySet().removeIf(entrada -> {
                Balde balde = entrada.getValue();
                synchronized (balde) {
                    return agora - balde.inicioJanela >= JANELA_MILLIS;
                }
            });
        }
    }

    private String chaveDoCliente(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getName() != null
                && !"anonymousUser".equals(authentication.getName())) {
            return "user:" + authentication.getName();
        }
        return "ip:" + request.getRemoteAddr();
    }

    private static final class Balde {
        private long inicioJanela;
        private int contador;

        private Balde(long inicioJanela) {
            this.inicioJanela = inicioJanela;
            this.contador = 0;
        }
    }
}
