package dev.akash.productservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI productServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("FlashCart - Product Service API")
                        .description(
                                "REST APIs for product catalog, " +
                                        "category management and product administration."
                        )
                        .version("1.0.0")
                );
    }

    @Bean
    public GroupedOpenApi publicProductApi() {
        return GroupedOpenApi.builder()
                .group("public-products")
                .displayName("Public Product APIs")
                .pathsToMatch(
                        "/api/v1/products",
                        "/api/v1/products/**"
                )
                .build();
    }

    @Bean
    public GroupedOpenApi adminProductApi() {
        return GroupedOpenApi.builder()
                .group("admin-products")
                .displayName("Admin Product APIs")
                .pathsToMatch(
                        "/api/v1/admin/products",
                        "/api/v1/admin/products/**"
                )
                .build();
    }

    @Bean
    public GroupedOpenApi categoryApi() {
        return GroupedOpenApi.builder()
                .group("categories")
                .displayName("Category APIs")
                .pathsToMatch(
                        "/api/v1/categories",
                        "/api/v1/categories/**"
                )
                .build();
    }
}