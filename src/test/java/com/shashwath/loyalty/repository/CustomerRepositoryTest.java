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

/**
 * Checks that customers are stored correctly, using a real H2 database in memory.
 *
 * <p>{@code @DataJpaTest} loads only the database part of the app, with no controllers. Each test
 * runs in a transaction that is undone at the end, like {@code TestCase} in Django. WHY that
 * matters: no test can see data left behind by another one.
 */
@DataJpaTest
class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    // JPA's EntityManager is like a Session in SQLAlchemy: it tracks the objects we load and save.
    // TestEntityManager is a small version of it made for tests.
    @Autowired
    private TestEntityManager entityManager;

    // JdbcTemplate runs plain SQL, without entities, like cursor.execute(...) in Python.
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void savedCustomerGetsIdAndCreatedAtAndCanBeReadBack() {
        Customer saved = customerRepository.save(new Customer("Asha Rao", "asha@example.com"));

        // flush sends any waiting SQL to the database. clear makes JPA forget its objects.
        // WHY: without clear, findById would hand back the same object from memory, and the
        // test would prove nothing about the database.
        entityManager.flush();
        entityManager.clear();

        assertThat(saved.getId()).isNotNull();

        // findById returns an Optional: a box that is either empty or holds one customer.
        // It is Java's safer answer to returning None. orElseThrow fails the test if it is empty.
        Customer found = customerRepository.findById(saved.getId()).orElseThrow();

        // A different object proves that this really is a fresh read.
        assertThat(found).isNotSameAs(saved);
        assertThat(found.getName()).isEqualTo("Asha Rao");
        assertThat(found.getEmail()).isEqualTo("asha@example.com");
        // Exactly the same time as before saving. This works because Customer cuts the time to
        // microseconds, which is as precise as the database column.
        // saved.getCreatedAt() is checked too, so that two nulls could not pass as equal.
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

        // "() -> ..." is a lambda, like lambda: ... in Python. It delays the call so that
        // assertThatThrownBy can run it and catch the error, like pytest.raises.
        // WHY saveAndFlush: it sends the SQL right away, so the error happens here and not later.
        // The database rejects the row, and Spring turns its error into this exception.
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

        // WHY plain SQL: our Java code offers no way to set a negative balance, and that is good.
        // This plays the part of a bug that gets past the Java code, to prove that the database
        // still says no. The name shows that it was this rule and not another one.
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

        // The balance is 100, so 99 lifetime points would mean that one point came from nowhere.
        assertThatThrownBy(() -> jdbcTemplate.update(
                "update customers set lifetime_points = 99 where id = ?", saved.getId()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_CUSTOMERS_LIFETIME_POINTS");
    }
}
