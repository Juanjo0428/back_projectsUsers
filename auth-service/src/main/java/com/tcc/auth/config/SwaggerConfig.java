package com.tcc.auth.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("TCC Enterprise Hub - Auth Service API")
                        .version("1.0.0")
                        .description("API para autenticación y gestión de usuarios")
                        .contact(new Contact()
                                .name("TCC Team")
                                .email("support@tcc.com")));
    }
}

