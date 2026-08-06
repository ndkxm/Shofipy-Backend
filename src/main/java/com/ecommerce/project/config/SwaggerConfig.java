package com.ecommerce.project.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {
    @Bean
    public OpenAPI openAPI() {
        SecurityScheme bearerScheme = new SecurityScheme().type(SecurityScheme.Type.HTTP)
                .scheme("bearer").bearerFormat("JWT").description("JWT Bearer Token");
        SecurityRequirement bearerRequirement = new SecurityRequirement().addList("Bearer Authentication");
        return new OpenAPI().components(
                new Components().addSecuritySchemes("Bearer Authentication", bearerScheme))
                .info( new Info()
                        .title("SpringBoot Ecommerce Project")
                        .description("This is my ecommerce project using SpringBoot")
                        .version("1.0")
                        .contact(new Contact()
                                .email("kiennd711@gmail.com"))
                )
                .addSecurityItem(bearerRequirement);
    }
}
