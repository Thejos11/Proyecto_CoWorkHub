package com.coworkhub.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AppConfig {

    /**
     * La hora actual se inyecta para poder fijarla en las pruebas (RN-03 y RN-08).
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public OpenAPI coworkhubOpenApi() {
        final String schemeName = "bearerAuth";
        return new OpenAPI()
                .servers(java.util.List.of(new Server().url("http://localhost:8080")
                        .description("Servidor local")))
                .info(new Info()
                        .title("CoWorkHub API")
                        .version("1.0.0")
                        .description("""
                                API REST para la gestión de una red de coworking.
                                Roles: ADMIN, RECEPTIONIST y MEMBER.
                                Los endpoints protegidos requieren el encabezado Authorization: Bearer <token>.
                                """)
                        .contact(new Contact().name("Proyecto final Spring Boot")))
                .addSecurityItem(new SecurityRequirement().addList(schemeName))
                .components(new Components().addSecuritySchemes(schemeName,
                        new SecurityScheme()
                                .name(schemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
