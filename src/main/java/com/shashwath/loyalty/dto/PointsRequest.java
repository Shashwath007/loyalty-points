package com.shashwath.loyalty.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * The JSON a client sends to change a customer's points. Earning uses it now, and redeeming will use
 * it in Step 9.
 *
 * <p>The new rules here:
 * <ul>
 *   <li>{@code @NotNull}: the value must be present. {@code @NotBlank} only works on text</li>
 *   <li>{@code @Positive}: must be greater than 0, like {@code Field(gt=0)} in Pydantic</li>
 *   <li>{@code @Max}: must not be larger than this. WHY a limit: it stops a typing mistake, such as
 *       a few zeros too many, from creating a huge balance</li>
 * </ul>
 *
 * <p>WHY points is a Long and not a long: a long can never be null, so a missing value would turn
 * into 0. The client would then hear "must be greater than 0", which is confusing. A Long arrives as
 * null, so we can say that the value is missing.
 */
public record PointsRequest(
        @NotNull @Positive @Max(1_000_000) Long points,
        @NotBlank @Size(max = 255) String description) {

    // Strip the spaces, but leave null alone so that @NotBlank can report it.
    public PointsRequest {
        description = description == null ? null : description.strip();
    }
}
