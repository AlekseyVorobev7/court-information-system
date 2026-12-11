package com.example.court.configuration;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
/** Documents the teaching API and its JWT authentication flow. */
@Configuration
public class OpenApiConfiguration {
 @Bean public OpenAPI courtOpenApi(){return new OpenAPI()
  .info(new Info().title("Судебный кабинет API").version("v1")
   .description("Учебная система. Получите token через /api/v1/auth/login и вставьте его в Authorize. VIEWER читает, CLERK и ADMIN ведут дела, ADMIN управляет пользователями."))
  .components(new Components().addSecuritySchemes("bearerAuth",new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));}
}
