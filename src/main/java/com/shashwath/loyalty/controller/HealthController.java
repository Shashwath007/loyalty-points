package com.shashwath.loyalty.controller;

import com.shashwath.loyalty.dto.HealthResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Health", description = "Is the app running?")
@RestController
public class HealthController {

    @Operation(summary = "Check that the app is running")
    @GetMapping("/api/health")
    public HealthResponse health() {
        return new HealthResponse("UP", "loyalty-points");
    }
}
