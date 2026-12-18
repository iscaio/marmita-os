package br.com.marmitaos.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_BEARER_JWT = "bearerAuth";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MarmitaOS API")
                        .description("API de gestão de marmitas, despensa, receitas, dieta e sugestões com IA.")
                        .version("v1"))
                .components(new Components()
                        .addSecuritySchemes(ESQUEMA_BEARER_JWT, new SecurityScheme()
                                .name(ESQUEMA_BEARER_JWT)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Informe o token JWT obtido em /api/auth/login ou /api/auth/register.")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_BEARER_JWT));
    }
}
