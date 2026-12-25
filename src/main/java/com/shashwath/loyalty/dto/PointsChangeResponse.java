package com.shashwath.loyalty.dto;

import com.shashwath.loyalty.entity.Tier;

/**
 * The JSON we send back after points have changed: the new ledger entry, the new balance and the
 * customer's tier.
 *
 * <p>WHY all three: the frontend can show the result at once, without a second request. That includes
 * an upgrade, because the tier here is the one after the change.
 */
public record PointsChangeResponse(TransactionResponse transaction, long balance, Tier tier) {
}
