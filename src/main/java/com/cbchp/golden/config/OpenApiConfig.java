package com.cbchp.golden.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class OpenApiConfig {

    @Bean
    @Profile("!demo")
    public OpenAPI goldenMemberOpenApi() {
        return baseOpenApi()
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("Opaque token")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }

    @Bean
    @Profile("demo")
    public OpenAPI demoGoldenMemberOpenApi() {
        return baseOpenApi();
    }

    private static OpenAPI baseOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Golden Member Service API")
                        .version("0.1.0")
                        .description("The local demo profile does not require authorization. The default profile requires a bearer token."));
    }
}
