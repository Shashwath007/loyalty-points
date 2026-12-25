package com.shashwath.loyalty.dto;

import com.shashwath.loyalty.entity.Tier;
import java.time.Instant;

/**
 * The JSON we send back for a customer, like a response_model in FastAPI.
 *
 * <p>WHY we never return the Customer entity itself:
 * <ul>
 *   <li>The entity describes the database table, and this record describes the API. Keeping them
 *       apart means a change to the table does not silently change the API for our clients.</li>
 *   <li>A private column added to the entity later would show up in the JSON by accident. Here,
 *       only the fields we list are ever sent.</li>
 * </ul>
 *
 * <p>The balance is what the customer can spend now. The lifetime points are everything they ever
 * earned, and they decide the tier. The tier becomes its name in the JSON, such as "GOLD".
 */
public record CustomerResponse(
        Long id,
        String name,
        String email,
        long balance,
        long lifetimePoints,
        Tier tier,
        Instant createdAt) {
}
