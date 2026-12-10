package com.kqm.publishing.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI kqmOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Knowledge of Quantum Medicine Publishing API")
                .version("v1")
                .description("Backend API for pathologyprasunna.com, Enterprise Admin Panel, and JSS Android/iOS Applications.")
                .contact(new Contact()
                    .name("Dr. Siva Kumar — Knowledge of Quantum Medicine")
                    .email("support@pathologyprasunna.com")))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
            .components(new Components()
                .addSecuritySchemes("bearerAuth", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")));
    }
}
