package com.stockflow.config;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType; import io.swagger.v3.oas.annotations.security.*;
import io.swagger.v3.oas.models.OpenAPI; import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.*;
@Configuration
@SecurityScheme(name="bearerAuth",type=SecuritySchemeType.HTTP,scheme="bearer",bearerFormat="JWT")
public class OpenApiConfig {
 @Bean OpenAPI openAPI(){ return new OpenAPI().info(new Info().title("StockFlow API")
   .description("Order & Inventory Management System. Login, copy the JWT, click Authorize.").version("1.0.0")); }
}
