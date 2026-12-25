package com.shashwath.loyalty.dto;

/**
 * The JSON we send back for a points balance.
 *
 * <p>WHY Long for the id and long for the balance: Long can be null and long cannot. A balance is
 * always a number, so the simpler type fits.
 */
public record BalanceResponse(Long customerId, long balance) {
}
