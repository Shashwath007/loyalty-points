package com.shashwath.loyalty.dto;

import com.shashwath.loyalty.entity.TransactionType;
import java.time.Instant;

public record TransactionResponse(
        Long id, TransactionType type, long points, String description, Instant createdAt) {
}
