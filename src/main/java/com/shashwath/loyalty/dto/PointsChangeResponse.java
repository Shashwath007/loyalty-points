package com.shashwath.loyalty.dto;

/**
 * The JSON we send back after points have changed: the new ledger entry and the new balance.
 *
 * <p>WHY both: the frontend can show the result at once, without a second request for the balance.
 */
public record PointsChangeResponse(TransactionResponse transaction, long balance) {
}
