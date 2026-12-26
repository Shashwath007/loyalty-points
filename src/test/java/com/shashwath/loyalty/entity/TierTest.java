package com.shashwath.loyalty.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TierTest {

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
