package com.expensetracker.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * General API metadata shown at the top of the generated Swagger UI / OpenAPI document.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI expenseTrackerOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Expense Tracker API")
                        .description("A REST API for tracking personal expenses: categorize spending, record "
                                + "expenses with an amount/date/category, filter and paginate the expense list by "
                                + "category and an inclusive date range, export a filtered set of expenses as CSV, "
                                + "and generate a monthly spending report broken down by category. Built as a "
                                + "portfolio project demonstrating a layered Spring Boot architecture with "
                                + "validation, consistent error handling, aggregation logic, manual RFC 4180 CSV "
                                + "writing, and OpenAPI documentation.")
                        .version("v1.0")
                        .contact(new Contact().name("Arpit Kumar").email("arpit23111999@gmail.com"))
                        .license(new License().name("MIT")));
    }
}
