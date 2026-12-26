package com.shashwath.loyalty.entity;

/** The reward tiers and their limits. */
public enum Tier {

    // forLifetimePoints relies on the order from lowest to highest.
    SILVER(0),
    GOLD(1_000),
    PLATINUM(5_000);

    private final long minimumLifetimePoints;

    Tier(long minimumLifetimePoints) {
        this.minimumLifetimePoints = minimumLifetimePoints;
    }

    /** Returns the highest tier that is reached with this many lifetime points. */
    public static Tier forLifetimePoints(long lifetimePoints) {
        if (lifetimePoints < 0) {
            throw new IllegalArgumentException("Lifetime points must not be negative");
        }
        Tier reached = SILVER;
        for (Tier tier : values()) {
            if (lifetimePoints >= tier.minimumLifetimePoints) {
                reached = tier;
            }
        }
        return reached;
    }
}
