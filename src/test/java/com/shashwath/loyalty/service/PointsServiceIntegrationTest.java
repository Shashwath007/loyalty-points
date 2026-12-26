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
 * Checks with a real database that the balance and the ledger agree, also after a rollback.
 *
 * <p>Not {@code @Transactional}: the service would join the transaction of the test, and nothing
 * would be committed or rolled back while the test is looking.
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

    // The ledger entries go first because of the foreign key.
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

        // Skips the validation of the controller, so saving the entry fails after the points have
        // been added in memory.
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

    private long savedBalance() {
        return customerRepository.findById(customerId).orElseThrow().getPointsBalance();
    }

    // The balance calculated from the ledger alone.
    private long ledgerTotal() {
        return pointTransactionRepository.findAll().stream()
                .mapToLong((PointTransaction entry) -> entry.getType() == TransactionType.EARN
                        ? entry.getPoints()
                        : -entry.getPoints())
                .sum();
    }
}
