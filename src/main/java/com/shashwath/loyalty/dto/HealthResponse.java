package com.shashwath.loyalty.dto;

/**
 * The data we send back from the health endpoint.
 *
 * <p>DTO means "data transfer object": a class that only carries data in or out of the API, like a
 * Pydantic response model in FastAPI.
 *
 * <p>WHY a record: it is a short way to write a class that only holds values, much like
 * {@code @dataclass(frozen=True)} in Python. Java writes the constructor, the read methods,
 * equals and toString for us, and the values cannot change after creation.
 *
 * <p>Each field name becomes a key in the JSON.
 */
public record HealthResponse(String status, String application) {
}
