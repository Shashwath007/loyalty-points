package com.shashwath.loyalty.dto;

import com.shashwath.loyalty.entity.Tier;

/** Contains the balance and the tier after the change, so that a client needs no second request. */
public record PointsChangeResponse(TransactionResponse transaction, long balance, Tier tier) {
}
