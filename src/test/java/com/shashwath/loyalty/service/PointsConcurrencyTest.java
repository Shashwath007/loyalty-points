package com.shashwath.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.SoftAssertions.assertSoftly;

import com.shashwath.loyalty.dto.PointsRequest;
import com.shashwath.loyalty.entity.Customer;
import com.shashwath.loyalty.entity.PointTransaction;
import com.shashwath.loyalty.entity.TransactionType;
import com.shashwath.loyalty.exception.InsufficientPointsException;
import com.shashwath.loyalty.repository.CustomerRepository;
import com.shashwath.loyalty.repository.PointTransactionRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Lost updates and double spending only appear when requests overlap, so the other tests would also
 * pass without the row lock.
 *
 * <p>Not {@code @Transactional}: the other threads could not see a customer that has not been
 * committed.
 */
@SpringBootTest
class PointsConcurrencyTest {

    private static final int THREADS = 20;

    // Lets a stuck test fail instead of hanging. Longer than the 3 seconds that a request waits for
    // a lock.
    private static final int MAX_WAIT_SECONDS = 30;

    @Autowired
    private PointsService pointsService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private PointTransactionRepository pointTransactionRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private ExecutorService threadPool;

    private Long customerId;

    @BeforeEach
    void setUp() {
        threadPool = Executors.newFixedThreadPool(THREADS);
        customerId = customerRepository.save(new Customer("Asha Rao", "asha@example.com")).getId();
    }

    // Stop the threads first. The ledger entries go before the customer because of the foreign key.
    @AfterEach
    void cleanUp() throws InterruptedException {
        threadPool.shutdownNow();
        boolean stopped = threadPool.awaitTermination(MAX_WAIT_SECONDS, TimeUnit.SECONDS);
        pointTransactionRepository.deleteAll();
        customerRepository.deleteAll();
        assertThat(stopped).as("all threads stopped").isTrue();
    }

    @Test
    void twentyRedeemsAtOnceNeverSpendMoreThanTheBalance() throws Exception {
        pointsService.earn(customerId, new PointsRequest(100L, "Order 1001"));

        List<Throwable> errors = runInAllThreadsAtOnce(
                () -> pointsService.redeem(customerId, new PointsRequest(10L, "Rush")));

        long refused = errors.stream()
                .filter(error -> error instanceof InsufficientPointsException)
                .count();
        List<Throwable> otherErrors = errors.stream()
                .filter(error -> !(error instanceof InsufficientPointsException))
                .toList();

        assertSoftly(softly -> {
            softly.assertThat(otherErrors).as("unexpected errors").isEmpty();
            softly.assertThat(THREADS - errors.size()).as("successful redeems").isEqualTo(10);
            softly.assertThat(refused).as("refused redeems").isEqualTo(10);
            softly.assertThat(savedBalance()).as("saved balance").isZero();
            softly.assertThat(ledgerTotal()).as("ledger total").isZero();
        });
    }

    @Test
    void twentyEarnsAtOnceLoseNoPoints() throws Exception {
        List<Throwable> errors = runInAllThreadsAtOnce(
                () -> pointsService.earn(customerId, new PointsRequest(5L, "Rush")));

        assertSoftly(softly -> {
            softly.assertThat(errors).as("errors").isEmpty();
            softly.assertThat(savedBalance()).as("saved balance").isEqualTo(100);
            softly.assertThat(pointTransactionRepository.count()).as("ledger entries")
                    .isEqualTo(20);
            softly.assertThat(ledgerTotal()).as("ledger total").isEqualTo(100);
        });
    }

    @Test
    void redeemGivesUpWhenTheRowStaysLocked() throws Exception {
        pointsService.earn(customerId, new PointsRequest(100L, "Order 1001"));

        CountDownLatch rowIsLocked = new CountDownLatch(1);
        CountDownLatch releaseTheRow = new CountDownLatch(1);

        // Holds the row lock until the signal is given.
        Future<?> lockHolder = threadPool.submit(
                () -> transactionTemplate.executeWithoutResult(transaction -> {
                    customerRepository.findByIdForUpdate(customerId).orElseThrow();
                    rowIsLocked.countDown();
                    waitFor(releaseTheRow);
                }));

        try {
            waitFor(rowIsLocked);

            assertThatThrownBy(
                    () -> pointsService.redeem(customerId, new PointsRequest(10L, "Too slow")))
                    .isInstanceOf(PessimisticLockingFailureException.class);
        } finally {
            releaseTheRow.countDown();
        }
        lockHolder.get(MAX_WAIT_SECONDS, TimeUnit.SECONDS);

        assertThat(savedBalance()).isEqualTo(100);
        assertThat(pointTransactionRepository.count()).isEqualTo(1);
        assertThat(ledgerTotal()).isEqualTo(100);
    }

    // Runs the action once in every thread and returns the exceptions that were thrown.
    private List<Throwable> runInAllThreadsAtOnce(Runnable action) throws Exception {
        // Two latches, because starting a thread takes time. All threads report that they are ready
        // and then start together.
        CountDownLatch everyoneIsReady = new CountDownLatch(THREADS);
        CountDownLatch startSignal = new CountDownLatch(1);

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            futures.add(threadPool.submit(() -> {
                everyoneIsReady.countDown();
                waitFor(startSignal);
                action.run();
            }));
        }

        waitFor(everyoneIsReady);
        startSignal.countDown();

        List<Throwable> errors = new ArrayList<>();
        for (Future<?> future : futures) {
            try {
                future.get(MAX_WAIT_SECONDS, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                errors.add(e.getCause());
            }
        }
        return errors;
    }

    private static void waitFor(CountDownLatch latch) {
        try {
            if (!latch.await(MAX_WAIT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Waited too long for another thread");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Stopped while waiting for another thread", e);
        }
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
