package com.shashwath.loyalty.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shashwath.loyalty.exception.InsufficientPointsException;
import org.junit.jupiter.api.Test;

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

    // After redeeming everything, the balance has room for one more point, but the lifetime points
    // do not. So only the second addition fails, and the first must not be kept.
    @Test
    void addPointsChangesNothingWhenTheLifetimePointsWouldOverflow() {
        Customer customer = new Customer("Asha Rao", "asha@example.com");
        customer.addPoints(Long.MAX_VALUE);
        customer.redeemPoints(Long.MAX_VALUE);

        assertThatThrownBy(() -> customer.addPoints(1))
                .isInstanceOf(ArithmeticException.class);

        assertThat(customer.getPointsBalance()).isZero();
        assertThat(customer.getLifetimePoints()).isEqualTo(Long.MAX_VALUE);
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
        // With 200 points left, the balance alone would only be SILVER.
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
