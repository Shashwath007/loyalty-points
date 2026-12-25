package com.shashwath.loyalty.dto;

import com.shashwath.loyalty.entity.TransactionType;
import java.time.Instant;

/**
 * The JSON we send back for one ledger entry. The type becomes its name in the JSON, such as "EARN".
 *
 * <p>Step 12 will use this again for the transaction history.
 */
public record TransactionResponse(
        Long id, TransactionType type, long points, String description, Instant createdAt) {
}
