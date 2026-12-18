package br.com.marmitaos.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Garante que o {@link RateLimitFilter} execute depois da autenticação JWT,
 * para que o limite seja aplicado por usuário autenticado.
 */
@Configuration
@RequiredArgsConstructor
public class FilterConfig {

    private final ObjectMapper objectMapper;

    @Bean
    public FilterRegistrationBean<RateLimitFilter> registrarRateLimitFilter() {
        FilterRegistrationBean<RateLimitFilter> registro =
                new FilterRegistrationBean<>(new RateLimitFilter(objectMapper));
        registro.addUrlPatterns("/api/ia/sugerir");
        registro.setOrder(Ordered.LOWEST_PRECEDENCE - 10);
        return registro;
    }
}
