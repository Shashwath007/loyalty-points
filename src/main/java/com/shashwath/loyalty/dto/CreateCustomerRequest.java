package com.shashwath.loyalty.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/**
 * The JSON a client sends to create a customer, like a Pydantic request model in FastAPI.
 *
 * <p>WHY it has no id or createdAt: the client must not choose them. The app sets both.
 *
 * <p>The annotations are the rules for each field, like {@code Field(min_length=1, max_length=100)}
 * in Pydantic:
 * <ul>
 *   <li>{@code @NotBlank}: must be present and contain more than just spaces</li>
 *   <li>{@code @Size}: limits the length. WHY these numbers: they match the database columns, so a
 *       value that is too long gets a clear 400 instead of a database error</li>
 *   <li>{@code @Email}: must look like an email address. It allows null and empty text, which is
 *       why {@code @NotBlank} is needed too</li>
 * </ul>
 *
 * <p>The rules do nothing by themselves. They run because the controller asks for it with
 * {@code @Valid}.
 *
 * <p>{@code @Schema} is only for the documentation, like {@code Field(examples=[...])} in Pydantic. WHY
 * we give examples: "Try it out" on the Swagger page then starts with values that work.
 */
public record CreateCustomerRequest(
        @Schema(example = "Asha Rao")
        @NotBlank @Size(max = 100) String name,

        @Schema(example = "asha@example.com")
        @NotBlank @Email @Size(max = 255) String email) {

    // A compact constructor: it has no parameter list, and it runs just before the values are
    // stored in the record. It is similar to a Pydantic validator with mode="before".
    //
    // WHY we clean the values here: Asha@Example.com and asha@example.com should count as the
    // same email. The database compares text exactly, so without this one person could sign up
    // twice. Doing it here means nobody can create a request that has not been cleaned.
    //
    // WHY the null checks: a missing JSON field arrives as null (Java's None), and calling
    // strip() on null crashes. We leave null alone so that @NotBlank can report it properly.
    //
    // WHY Locale.ROOT: lowercasing depends on the computer's language. In Turkish, for example,
    // "I" does not become "i". Locale.ROOT gives the same result on every computer.
    public CreateCustomerRequest {
        name = name == null ? null : name.strip();
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
