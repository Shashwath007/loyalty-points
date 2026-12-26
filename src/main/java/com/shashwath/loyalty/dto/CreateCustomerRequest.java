package com.shashwath.loyalty.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/**
 * The size limits match the database columns, so a value that is too long gives a 400 and not a
 * database error.
 */
public record CreateCustomerRequest(
        @Schema(example = "Asha Rao")
        @NotBlank @Size(max = 100) String name,

        @Schema(example = "asha@example.com")
        @NotBlank @Email @Size(max = 255) String email) {

    // Normalizes the values, so that Asha@Example.com and asha@example.com count as the same email.
    // Nulls are left for @NotBlank to report. Locale.ROOT keeps the result independent of the
    // server's language (in Turkish, "I" does not become "i").
    public CreateCustomerRequest {
        name = name == null ? null : name.strip();
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
