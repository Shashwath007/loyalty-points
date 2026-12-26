package com.shashwath.loyalty.controller;

import com.shashwath.loyalty.dto.HealthResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Answers the question "is the app running?".
 *
 * <p>Spring Boot Actuator offers a ready-made health check. We write this one by hand to learn how
 * a controller works.
 *
 * <p>{@code @RestController} tells Spring two things: this class handles web requests, and whatever
 * its methods return should be written to the response body as JSON. It is similar to a FastAPI
 * APIRouter. Spring creates the object for us, so we never write {@code new HealthController()}.
 *
 * <p>{@code @Tag} and {@code @Operation} are only for the documentation. A tag is the heading of a
 * group on the Swagger page, and an operation's summary is the short text next to an endpoint. They
 * are like {@code tags=["Health"]} and {@code summary="..."} in FastAPI, and change nothing in how the
 * app works.
 */
@Tag(name = "Health", description = "Is the app running?")
@RestController
public class HealthController {

    // @GetMapping connects GET requests for this path to the method below,
    // like @app.get("/api/health") in FastAPI.
    // We return a plain Java object. A library called Jackson turns it into JSON, and Spring
    // sends status 200 unless we ask for something else.
    @Operation(summary = "Check that the app is running")
    @GetMapping("/api/health")
    public HealthResponse health() {
        return new HealthResponse("UP", "loyalty-points");
    }
}
