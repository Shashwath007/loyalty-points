package com.shashwath.loyalty.entity;

/**
 * The reward tiers, from lowest to highest.
 *
 * <p>In Java, enum values can carry data and have methods. SILVER(0) calls the constructor below, so
 * every tier knows its own limit. Python can do this too, with an Enum that has an
 * {@code __init__}.
 *
 * <p>WHY the limits are only here: if the number 1000 were written in several places, someone could
 * change one of them and forget the others, and the app would then disagree with itself.
 */
public enum Tier {

    // Keep these in order, from lowest to highest, because forLifetimePoints relies on it.
    SILVER(0),
    GOLD(1_000),
    PLATINUM(5_000);

    // final: the limit is set once and can never change while the app runs.
    private final long minimumLifetimePoints;

    // Nobody can call this from outside. Java runs it once for each value above.
    Tier(long minimumLifetimePoints) {
        this.minimumLifetimePoints = minimumLifetimePoints;
    }

    /**
     * Returns the highest tier that has been reached with this many points.
     *
     * <p>"static" means that it belongs to the enum itself, like {@code @staticmethod} in Python. We
     * call it as {@code Tier.forLifetimePoints(1200)}.
     */
    public static Tier forLifetimePoints(long lifetimePoints) {
        // Nobody can earn less than nothing, so a negative number means there is a bug somewhere.
        if (lifetimePoints < 0) {
            throw new IllegalArgumentException("Lifetime points must not be negative");
        }
        // values() returns all tiers in the order above. We go up and remember the last one that
        // was reached.
        Tier reached = SILVER;
        for (Tier tier : values()) {
            if (lifetimePoints >= tier.minimumLifetimePoints) {
                reached = tier;
            }
        }
        return reached;
    }
}
