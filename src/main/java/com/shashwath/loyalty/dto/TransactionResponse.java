package com.shashwath.loyalty.dto;

import com.shashwath.loyalty.entity.TransactionType;
import java.time.Instant;

/**
 * The JSON we send back for one ledger entry. The type becomes its name in the JSON, such as "EARN".
 *
 * <p>It is used in the answer to earn and redeem, and for every entry in the transaction history.
 */
public record TransactionResponse(
        Long id, TransactionType type, long points, String description, Instant createdAt) {
}
