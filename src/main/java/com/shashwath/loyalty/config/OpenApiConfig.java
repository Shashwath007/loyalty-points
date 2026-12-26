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
 * Settings for the documentation of our API.
 *
 * <p>OpenAPI is a standard way to describe an API in JSON. Swagger UI is a web page that shows this
 * description and lets you try the endpoints. FastAPI has both built in. In Spring, a library called
 * springdoc adds them. It reads our controllers and records, much like FastAPI reads type hints:
 * <ul>
 *   <li>/swagger-ui.html is the page, like /docs in FastAPI</li>
 *   <li>/v3/api-docs is the JSON, like /openapi.json in FastAPI</li>
 * </ul>
 *
 * <p>A public production app might switch these pages off, so that strangers do not get a full map of
 * the API. These two properties do that: {@code springdoc.api-docs.enabled=false} and
 * {@code springdoc.swagger-ui.enabled=false}.
 *
 * <p>{@code @Configuration} marks a class that sets things up. Spring runs its {@code @Bean} methods at
 * startup and keeps the objects they return.
 *
 * <p>How {@code @Bean} differs from {@code @Component} and {@code @Service}: those go on a class that
 * we wrote, and Spring creates the object itself. {@code @Bean} goes on a method, and we create the
 * object. WHY we need it here: the class OpenAPI comes from a library, so we cannot put an annotation
 * on it.
 */
@Configuration
public class OpenApiConfig {

    // The title and text at the top of the page, like FastAPI(title=..., version=...).
    @Bean
    public OpenAPI loyaltyPointsOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Loyalty Points API")
                .version("1.0")
                .description("Register customers, let them earn and redeem points, "
                        + "and see their reward tier and history."));
    }

    // springdoc calls this after it has described all endpoints, so we can still add something.
    //
    // WHY we describe errors here: every error in this app has the same shape, ApiError. Writing
    // that on each method would be the same lines eight times, and easy to forget on a new one.
    // In OpenAPI, "default" means "any status that is not listed", which fits exactly. We only
    // add this one response, so the normal success responses stay as they are.
    @Bean
    public OpenApiCustomizer documentErrors() {
        return openApi -> {
            // Describe ApiError and the FieldError inside it once, under a name. WHY we do it
            // ourselves: no controller method returns ApiError, so springdoc does not add it.
            // "true" asks for the OpenAPI 3.1 format, which springdoc uses for everything else.
            // Without it, the description would lack the line that says ApiError is an object.
            ModelConverters.getInstance(true).readAll(ApiError.class)
                    .forEach(openApi.getComponents()::addSchemas);

            // $ref is a link to that description, so it is not repeated for every operation.
            Schema<?> linkToApiError = new Schema<>().$ref("#/components/schemas/ApiError");
            ApiResponse anyError = new ApiResponse()
                    .description("Any error")
                    .content(new Content().addMediaType(
                            "application/json", new MediaType().schema(linkToApiError)));

            // An operation is one HTTP method on one path, such as GET /api/health.
            openApi.getPaths().values().stream()
                    .flatMap(path -> path.readOperations().stream())
                    .forEach(operation ->
                            operation.getResponses().addApiResponse("default", anyError));
        };
    }
}
