package com.shashwath.loyalty.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Used for earning and redeeming. The points are always positive, because the endpoint gives the
 * direction. The upper limit catches typing mistakes. Points is a Long, so that a missing value is
 * reported as missing and does not become 0.
 */
public record PointsRequest(
        @Schema(example = "120")
        @NotNull @Positive @Max(1_000_000) Long points,

        @Schema(example = "Order 1001")
        @NotBlank @Size(max = 255) String description) {

    // Nulls are left for @NotBlank to report.
    public PointsRequest {
        description = description == null ? null : description.strip();
    }
}
