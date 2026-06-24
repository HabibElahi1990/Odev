package com.example.demo.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI imdbOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("IMDb REST API")
                        .description("Technical assignment API for querying IMDb non-commercial datasets")
                        .version("1.0.0"));
    }
}
