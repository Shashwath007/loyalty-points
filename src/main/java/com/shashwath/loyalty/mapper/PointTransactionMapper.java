package com.shashwath.loyalty.mapper;

import com.shashwath.loyalty.dto.TransactionResponse;
import com.shashwath.loyalty.entity.PointTransaction;
import org.springframework.stereotype.Component;

/**
 * Must not read the customer of an entry: it is loaded lazily, so a list would cause one extra
 * query per entry.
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
