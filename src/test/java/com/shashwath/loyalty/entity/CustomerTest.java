package com.shashwath.loyalty.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shashwath.loyalty.exception.InsufficientPointsException;
import org.junit.jupiter.api.Test;

/**
 * Checks the rules inside Customer. There is no Spring, no database and no fake here, because an
 * entity is a normal class that we can create with new.
 */
class CustomerTest {

    @Test
    void addPointsIncreasesTheBalance() {
        Customer customer = new Customer("Asha Rao", "asha@example.com");

        customer.addPoints(120);
        customer.addPoints(30);

        assertThat(customer.getPointsBalance()).isEqualTo(150);
    }

    @Test
    void addPointsRejectsZeroAndNegativeNumbers() {
        Customer customer = new Customer("Asha Rao", "asha@example.com");
        customer.addPoints(100);

        assertThatThrownBy(() -> customer.addPoints(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> customer.addPoints(-50))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(customer.getPointsBalance()).isEqualTo(100);
    }

    @Test
    void earningPointsMovesTheCustomerUpThroughTheTiers() {
        Customer customer = new Customer("Asha Rao", "asha@example.com");
        assertThat(customer.getTier()).isEqualTo(Tier.SILVER);

        customer.addPoints(999);
        assertThat(customer.getTier()).isEqualTo(Tier.SILVER);

        customer.addPoints(1);
        assertThat(customer.getTier()).isEqualTo(Tier.GOLD);

        customer.addPoints(4000);
        assertThat(customer.getTier()).isEqualTo(Tier.PLATINUM);
        assertThat(customer.getLifetimePoints()).isEqualTo(5000);
    }

    @Test
    void redeemingKeepsTheLifetimePointsAndTheTier() {
        Customer customer = new Customer("Asha Rao", "asha@example.com");
        customer.addPoints(1000);

        customer.redeemPoints(800);

        assertThat(customer.getPointsBalance()).isEqualTo(200);
        assertThat(customer.getLifetimePoints()).isEqualTo(1000);
        // 200 points alone would only be SILVER. The tier looks at what was earned.
        assertThat(customer.getTier()).isEqualTo(Tier.GOLD);
    }

    @Test
    void redeemPointsLowersTheBalanceDownToZero() {
        Customer customer = new Customer("Asha Rao", "asha@example.com");
        customer.addPoints(100);

        customer.redeemPoints(30);
        assertThat(customer.getPointsBalance()).isEqualTo(70);

        customer.redeemPoints(70);
        assertThat(customer.getPointsBalance()).isZero();
    }

    // 101 is only one point too many. WHY so close: a mistake such as > instead of >= shows up
    // exactly at the limit.
    @Test
    void redeemPointsRejectsMoreThanTheBalance() {
        Customer customer = new Customer("Asha Rao", "asha@example.com");
        customer.addPoints(100);

        assertThatThrownBy(() -> customer.redeemPoints(101))
                .isInstanceOf(InsufficientPointsException.class)
                .hasMessage("Not enough points: 101 requested, 100 available");

        assertThat(customer.getPointsBalance()).isEqualTo(100);
    }

    @Test
    void redeemPointsRejectsZeroAndNegativeNumbers() {
        Customer customer = new Customer("Asha Rao", "asha@example.com");
        customer.addPoints(100);

        assertThatThrownBy(() -> customer.redeemPoints(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> customer.redeemPoints(-50))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(customer.getPointsBalance()).isEqualTo(100);
    }
}
