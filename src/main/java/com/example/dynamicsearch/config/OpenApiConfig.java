package com.example.dynamicsearch.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Dynamic Search Filter API")
                        .description("""
                                ## Spring Boot Dynamic Search Filter
                                
                                Industry-standard implementation of dynamic query filtering using **JPA Specifications (Criteria API)**.
                                
                                ### Supported Filter Operations
                                | Operation    | Description                            | Example Field Types  |
                                |--------------|----------------------------------------|----------------------|
                                | `EQ`         | Exact match                            | All types            |
                                | `NE`         | Not equal                              | All types            |
                                | `LIKE`       | Contains (case-insensitive)            | String               |
                                | `STARTS_WITH`| Starts with (case-insensitive)         | String               |
                                | `ENDS_WITH`  | Ends with (case-insensitive)           | String               |
                                | `GT`         | Greater than                           | Number, Date         |
                                | `GTE`        | Greater than or equal                  | Number, Date         |
                                | `LT`         | Less than                              | Number, Date         |
                                | `LTE`        | Less than or equal                     | Number, Date         |
                                | `BETWEEN`    | Between two values (inclusive)         | Number, Date         |
                                | `IN`         | In a list of values                    | All types            |
                                | `IS_NULL`    | Is null                                | All types            |
                                | `IS_NOT_NULL`| Is not null                            | All types            |
                                
                                ### Logical Operators
                                - **AND** (default): All conditions must match
                                - **OR**: Any condition must match
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Dynamic Search Filter")
                                .email("support@example.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Local Development Server")
                ));
    }
}
