package br.com.gentegestao.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Metadados da documentação OpenAPI, publicada em {@code /swagger-ui.html} e {@code /v3/api-docs}. */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    /** @return descrição da API exibida no Swagger UI */
    @Bean
    OpenAPI genteGestaoOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Gente & Gestão API")
                .version("v1")
                .description("Colaboradores, departamentos e cargos. Endpoints de negócio sob /api/v1 "
                        + "(ADR 0004). Eventos de domínio são publicados de forma assíncrona via outbox (ADR 0002)."));
    }
}
