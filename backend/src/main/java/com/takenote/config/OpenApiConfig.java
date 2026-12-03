package com.takenote.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI takenoteOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("TakeNote API")
                        .description("TakeNote study notes REST API")
                        .version("1.0.0")
                        .contact(new Contact().name("TakeNote")));
    }
}
