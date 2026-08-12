package com.example.onestepcredit.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI oneStepCreditOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("OneStep Credit API")
                        .version("1.0.0")
                        .description("""
                                API de registro y consulta de creditos.

                                Al registrar un credito se encola de forma automatica un correo
                                de notificacion; el envio ocurre en segundo plano y no bloquea
                                la respuesta.

                                Todas las rutas requieren un JWT salvo POST /auth/login.
                                Usa el boton Authorize e introduce el token que devuelve el login.
                                """)
                        .contact(new Contact().name("Prueba tecnica Fya Social Capital"))
                        .license(new License().name("Uso academico")))
                .servers(List.of(
                        new Server().url("/api").description("Servidor actual")))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token devuelto por POST /auth/login")));
    }
}
