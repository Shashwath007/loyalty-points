package com.shashwath.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shashwath.loyalty.dto.PointsRequest;
import com.shashwath.loyalty.entity.Customer;
import com.shashwath.loyalty.entity.PointTransaction;
import com.shashwath.loyalty.entity.Tier;
import com.shashwath.loyalty.entity.TransactionType;
import com.shashwath.loyalty.exception.InsufficientPointsException;
import com.shashwath.loyalty.repository.CustomerRepository;
import com.shashwath.loyalty.repository.PointTransactionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Checks that the balance and the ledger stay in step, with the real service and a real H2 database.
 *
 * <p>An integration test checks that several real parts work together. The other service tests use
 * fakes, and a fake cannot show whether a transaction is really saved or undone.
 *
 * <p>WHY there is no {@code @Transactional} on this class: it would put the whole test inside one
 * big transaction. The service would join that one, so nothing would really be saved or undone
 * while the test is looking. Without it, every service call has its own transaction, just like in
 * the running app. The price is that we have to clean up ourselves.
 */
@SpringBootTest
class PointsServiceIntegrationTest {

    @Autowired
    private PointsService pointsService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private PointTransactionRepository pointTransactionRepository;

    private Long customerId;

    @BeforeEach
    void createCustomer() {
        customerId = customerRepository.save(new Customer("Asha Rao", "asha@example.com")).getId();
    }

    // @AfterEach runs after every test, even a failed one, like tearDown in unittest.
    // WHY the ledger entries go first: they point to the customer, and the foreign key does not
    // allow us to delete a customer that still has entries.
    @AfterEach
    void deleteTestData() {
        pointTransactionRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void earningTwiceKeepsTheBalanceAndTheLedgerEqual() {
        pointsService.earn(customerId, new PointsRequest(120L, "Order 1001"));
        pointsService.earn(customerId, new PointsRequest(30L, "Order 1002"));

        assertThat(savedBalance()).isEqualTo(150);
        assertThat(pointTransactionRepository.count()).isEqualTo(2);
        assertThat(ledgerTotal()).isEqualTo(150);
    }

    @Test
    void ifTheLedgerEntryCannotBeSavedTheBalanceDoesNotChange() {
        pointsService.earn(customerId, new PointsRequest(100L, "Order 1001"));

        // A missing description is normally stopped by @Valid in the controller. By calling the
        // service directly we get past that check, so saving the entry fails. At that point the
        // points have already been added to the customer object in memory.
        assertThatThrownBy(() -> pointsService.earn(customerId, new PointsRequest(50L, null)))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(savedBalance()).isEqualTo(100);
        assertThat(pointTransactionRepository.count()).isEqualTo(1);
        assertThat(ledgerTotal()).isEqualTo(100);
    }

    @Test
    void afterEarningAndRedeemingTheBalanceEqualsTheLedger() {
        pointsService.earn(customerId, new PointsRequest(100L, "Order 1001"));
        pointsService.redeem(customerId, new PointsRequest(30L, "Coffee voucher"));
        pointsService.earn(customerId, new PointsRequest(20L, "Order 1002"));

        assertThat(savedBalance()).isEqualTo(90);
        assertThat(pointTransactionRepository.count()).isEqualTo(3);
        assertThat(ledgerTotal()).isEqualTo(90);
    }

    @Test
    void aRefusedRedeemChangesNeitherTheBalanceNorTheLedger() {
        pointsService.earn(customerId, new PointsRequest(100L, "Order 1001"));

        assertThatThrownBy(
                () -> pointsService.redeem(customerId, new PointsRequest(101L, "Too much")))
                .isInstanceOf(InsufficientPointsException.class);

        assertThat(savedBalance()).isEqualTo(100);
        assertThat(pointTransactionRepository.count()).isEqualTo(1);
        assertThat(ledgerTotal()).isEqualTo(100);
    }

    @Test
    void theLifetimePointsAndTheTierSurviveARedeem() {
        pointsService.earn(customerId, new PointsRequest(900L, "Order 1001"));
        pointsService.earn(customerId, new PointsRequest(300L, "Order 1002"));
        pointsService.redeem(customerId, new PointsRequest(700L, "Gift card"));

        Customer found = customerRepository.findById(customerId).orElseThrow();
        assertThat(found.getPointsBalance()).isEqualTo(500);
        assertThat(found.getLifetimePoints()).isEqualTo(1200);
        assertThat(found.getTier()).isEqualTo(Tier.GOLD);
    }

    // Each call reads from the database again, because there is no transaction around the test.
    private long savedBalance() {
        return customerRepository.findById(customerId).orElseThrow().getPointsBalance();
    }

    // Works out the balance from the ledger alone. Every entry stores a positive number, so EARN
    // counts as plus and REDEEM as minus. In Python this would be:
    //   sum(e.points if e.type == "EARN" else -e.points for e in entries)
    // "condition ? a : b" is Java for "a if condition else b".
    private long ledgerTotal() {
        return pointTransactionRepository.findAll().stream()
                .mapToLong((PointTransaction entry) -> entry.getType() == TransactionType.EARN
                        ? entry.getPoints()
                        : -entry.getPoints())
                .sum();
    }
}
