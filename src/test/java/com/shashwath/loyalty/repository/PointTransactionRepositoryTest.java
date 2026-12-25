package com.shashwath.loyalty.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shashwath.loyalty.entity.Customer;
import com.shashwath.loyalty.entity.PointTransaction;
import com.shashwath.loyalty.entity.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** Checks that ledger entries are stored correctly, using a real H2 database in memory. */
@DataJpaTest
class PointTransactionRepositoryTest {

    @Autowired
    private PointTransactionRepository pointTransactionRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Customer customer;

    // Every entry needs a customer that is already saved, because of the foreign key.
    @BeforeEach
    void saveCustomer() {
        customer = entityManager.persistAndFlush(new Customer("Asha Rao", "asha@example.com"));
    }

    @Test
    void savedEntryCanBeReadBack() {
        PointTransaction saved = pointTransactionRepository.save(
                new PointTransaction(customer, TransactionType.EARN, 120, "Order 1001"));

        // Forget the objects in memory, so that the read really comes from the database.
        entityManager.flush();
        entityManager.clear();

        PointTransaction found = pointTransactionRepository.findById(saved.getId()).orElseThrow();

        assertThat(found).isNotSameAs(saved);
        assertThat(found.getCustomer().getId()).isEqualTo(customer.getId());
        assertThat(found.getType()).isEqualTo(TransactionType.EARN);
        assertThat(found.getPoints()).isEqualTo(120);
        assertThat(found.getDescription()).isEqualTo("Order 1001");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(found.getCreatedAt()).isEqualTo(saved.getCreatedAt());
    }

    @Test
    void entryWithZeroPointsIsRejectedByTheDatabase() {
        PointTransaction zeroPoints =
                new PointTransaction(customer, TransactionType.EARN, 0, "Nothing");

        // We also check the name of the constraint. WHY: a different broken rule would throw the
        // same kind of exception, and the test would then pass for the wrong reason.
        assertThatThrownBy(() -> pointTransactionRepository.saveAndFlush(zeroPoints))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_POINT_TRANSACTIONS_POINTS");
    }

    @Test
    void findByCustomerIdReturnsOnlyTheEntriesOfThatCustomerInPages() {
        Customer ravi = entityManager.persistAndFlush(new Customer("Ravi Kumar", "ravi@example.com"));
        // Ravi's entry is in the middle. WHY: it would show up on a page if the filter were missing.
        saveEntry(customer, "Order 1");
        saveEntry(customer, "Order 2");
        saveEntry(ravi, "Ravi order");
        saveEntry(customer, "Order 3");
        entityManager.flush();
        entityManager.clear();

        Sort newestFirst = Sort.by("id").descending();
        Page<PointTransaction> first = pointTransactionRepository.findByCustomerId(
                customer.getId(), PageRequest.of(0, 2, newestFirst));
        Page<PointTransaction> second = pointTransactionRepository.findByCustomerId(
                customer.getId(), PageRequest.of(1, 2, newestFirst));

        assertThat(first).extracting(PointTransaction::getDescription)
                .containsExactly("Order 3", "Order 2");
        assertThat(second).extracting(PointTransaction::getDescription)
                .containsExactly("Order 1");
        assertThat(first.getTotalElements()).isEqualTo(3);
        assertThat(first.getTotalPages()).isEqualTo(2);
    }

    private void saveEntry(Customer owner, String description) {
        pointTransactionRepository.save(
                new PointTransaction(owner, TransactionType.EARN, 10, description));
    }
}
