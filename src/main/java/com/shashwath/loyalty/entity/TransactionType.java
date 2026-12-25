package com.shashwath.loyalty.entity;

/**
 * What happened to the points in one ledger entry.
 *
 * <p>An enum is a fixed list of allowed values, like {@code class TransactionType(Enum)} in Python.
 * WHY not plain text: a typing mistake such as "EARNN" would only show up while the app is running.
 * With an enum, the code does not even compile.
 */
public enum TransactionType {

    /** Points were added. */
    EARN,

    /** Points were taken away, because the customer spent them. */
    REDEEM
}
