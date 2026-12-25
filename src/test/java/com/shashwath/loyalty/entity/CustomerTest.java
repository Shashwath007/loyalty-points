package com.shashwath.loyalty.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
}
