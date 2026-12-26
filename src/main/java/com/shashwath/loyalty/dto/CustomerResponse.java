package com.shashwath.loyalty.dto;

import com.shashwath.loyalty.entity.Tier;
import java.time.Instant;

/** Kept apart from the entity, so that a new column never appears in the API by accident. */
public record CustomerResponse(
        Long id,
        String name,
        String email,
        long balance,
        long lifetimePoints,
        Tier tier,
        Instant createdAt) {
}
