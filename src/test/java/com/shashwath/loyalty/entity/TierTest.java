package com.shashwath.loyalty.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Checks the limits of the reward tiers. */
class TierTest {

    // @ParameterizedTest runs the same test once for each line of data, like
    // @pytest.mark.parametrize("points, expected", [(0, "SILVER"), (999, "SILVER"), ...]).
    // @CsvSource holds the data. JUnit splits each line at the comma and converts the two texts
    // into the types of the parameters, here a long and a Tier.
    //
    // WHY these numbers: mistakes such as > instead of >= only show up right at a limit, so we
    // check the last value before it and the first value on it.
    @ParameterizedTest
    @CsvSource({
            "0, SILVER",
            "999, SILVER",
            "1000, GOLD",
            "4999, GOLD",
            "5000, PLATINUM",
            "1000000, PLATINUM"
    })
    void theTierDependsOnTheLifetimePoints(long lifetimePoints, Tier expected) {
        assertThat(Tier.forLifetimePoints(lifetimePoints)).isEqualTo(expected);
    }

    @Test
    void aNegativeNumberIsRejected() {
        assertThatThrownBy(() -> Tier.forLifetimePoints(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
