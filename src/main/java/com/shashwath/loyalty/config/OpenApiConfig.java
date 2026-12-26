package com.shashwath.loyalty.config;

import com.shashwath.loyalty.dto.ApiError;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The API documentation at /swagger-ui.html and /v3/api-docs. A public deployment can switch it off
 * with {@code springdoc.api-docs.enabled=false} and {@code springdoc.swagger-ui.enabled=false}.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI loyaltyPointsOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Loyalty Points API")
                .version("1.0")
                .description("Register customers, let them earn and redeem points, "
                        + "and see their reward tier and history."));
    }

    // Adds the shared error format to every operation as the "default" response, so that new
    // endpoints cannot forget it.
    @Bean
    public OpenApiCustomizer documentErrors() {
        return openApi -> {
            // No controller method returns ApiError, so springdoc does not add its schema. "true"
            // selects OpenAPI 3.1, which springdoc uses for the other schemas.
            ModelConverters.getInstance(true).readAll(ApiError.class)
                    .forEach(openApi.getComponents()::addSchemas);

            Schema<?> linkToApiError = new Schema<>().$ref("#/components/schemas/ApiError");
            ApiResponse anyError = new ApiResponse()
                    .description("Any error")
                    .content(new Content().addMediaType(
                            "application/json", new MediaType().schema(linkToApiError)));

            openApi.getPaths().values().stream()
                    .flatMap(path -> path.readOperations().stream())
                    .forEach(operation ->
                            operation.getResponses().addApiResponse("default", anyError));
        };
    }
}
