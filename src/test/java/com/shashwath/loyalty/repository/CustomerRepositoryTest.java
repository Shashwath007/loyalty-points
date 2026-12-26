package com.shashwath.loyalty.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shashwath.loyalty.entity.Customer;
import com.shashwath.loyalty.entity.Tier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void savedCustomerGetsIdAndCreatedAtAndCanBeReadBack() {
        Customer saved = customerRepository.save(new Customer("Asha Rao", "asha@example.com"));

        // Clear the persistence context, so that the next read really comes from the database.
        entityManager.flush();
        entityManager.clear();

        assertThat(saved.getId()).isNotNull();

        Customer found = customerRepository.findById(saved.getId()).orElseThrow();

        assertThat(found).isNotSameAs(saved);
        assertThat(found.getName()).isEqualTo("Asha Rao");
        assertThat(found.getEmail()).isEqualTo("asha@example.com");
        // Equal only because Customer cuts the time to microseconds. The null check keeps two nulls
        // from passing.
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(found.getCreatedAt()).isEqualTo(saved.getCreatedAt());
    }

    @Test
    void existsByEmailIsTrueOnlyForASavedEmail() {
        customerRepository.saveAndFlush(new Customer("Asha Rao", "asha@example.com"));

        assertThat(customerRepository.existsByEmail("asha@example.com")).isTrue();
        assertThat(customerRepository.existsByEmail("unknown@example.com")).isFalse();
    }

    @Test
    void savingADuplicateEmailIsRejected() {
        customerRepository.saveAndFlush(new Customer("Asha Rao", "asha@example.com"));

        assertThatThrownBy(() ->
                customerRepository.saveAndFlush(new Customer("Another Asha", "asha@example.com")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void balanceStartsAtZeroAndTheDatabaseRejectsANegativeOne() {
        Customer saved = customerRepository.saveAndFlush(new Customer("Asha Rao", "asha@example.com"));
        entityManager.clear();

        Customer found = customerRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getPointsBalance()).isZero();
        assertThat(found.getLifetimePoints()).isZero();
        assertThat(found.getTier()).isEqualTo(Tier.SILVER);

        // Plain SQL, because the entity offers no way to set a negative balance. The name of the
        // constraint shows that it was this rule that failed.
        assertThatThrownBy(() -> jdbcTemplate.update(
                "update customers set points_balance = -1 where id = ?", saved.getId()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_CUSTOMERS_POINTS_BALANCE");
    }

    @Test
    void theDatabaseRejectsLifetimePointsBelowTheBalance() {
        Customer customer = new Customer("Asha Rao", "asha@example.com");
        customer.addPoints(100);
        Customer saved = customerRepository.saveAndFlush(customer);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "update customers set lifetime_points = 99 where id = ?", saved.getId()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_CUSTOMERS_LIFETIME_POINTS");
    }
}
