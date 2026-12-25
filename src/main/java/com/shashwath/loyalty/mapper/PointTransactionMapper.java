package com.shashwath.loyalty.mapper;

import com.shashwath.loyalty.dto.TransactionResponse;
import com.shashwath.loyalty.entity.PointTransaction;
import org.springframework.stereotype.Component;

/**
 * Converts a ledger entry into the record we send to the client.
 *
 * <p>It leaves out the customer on purpose. The client already knows whose points it asked about, and
 * reading the customer here could cause an extra database query, because it is loaded lazily.
 */
@Component
public class PointTransactionMapper {

    public TransactionResponse toResponse(PointTransaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getType(),
                transaction.getPoints(),
                transaction.getDescription(),
                transaction.getCreatedAt());
    }
}
