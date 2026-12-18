package br.com.marmitaos.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(10_000);
        requestFactory.setReadTimeout(30_000);
        return RestClient.builder().requestFactory(requestFactory);
    }

    @Bean
    public RestClient geminiRestClient(RestClient.Builder restClientBuilder) {
        return restClientBuilder.clone()
                .baseUrl("https://generativelanguage.googleapis.com")
                .build();
    }
}
