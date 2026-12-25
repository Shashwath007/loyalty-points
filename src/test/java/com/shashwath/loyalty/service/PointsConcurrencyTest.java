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
 * Checks that points stay correct when many requests arrive at the same moment.
 *
 * <p>WHY this needs its own test: every other test makes one call after another. Lost updates and
 * "check then act" bugs only appear when calls overlap, so those tests would pass without the lock.
 *
 * <p>The tools, compared to Python:
 * <ul>
 *   <li>{@code ExecutorService}: a pool of threads that run the work we give them, like
 *       {@code ThreadPoolExecutor}. Java threads really run at the same time, on several processor
 *       cores. In standard Python, the GIL lets only one thread run Python code at a time</li>
 *   <li>{@code Future}: a ticket for a result that comes later, as in Python. {@code get} waits for
 *       it, like {@code future.result(timeout=...)}. If the work threw an exception, get throws an
 *       ExecutionException with the real one inside, called its cause</li>
 *   <li>{@code CountDownLatch}: a gate that opens when it has been counted down to 0. With a count
 *       of 1 it works like {@code threading.Event}: await is {@code wait()}, and countDown is
 *       {@code set()}</li>
 * </ul>
 *
 * <p>WHY there is no {@code @Transactional} on this class: a transaction belongs to one thread. The
 * other threads could not see a customer that this thread has not really saved yet.
 */
@SpringBootTest
class PointsConcurrencyTest {

    private static final int THREADS = 20;

    // The longest we wait for anything. WHY: if something goes wrong, the test should fail with an
    // error and not hang forever. It is longer than the 3 seconds that a request waits for a lock.
    private static final int MAX_WAIT_SECONDS = 30;

    @Autowired
    private PointsService pointsService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private PointTransactionRepository pointTransactionRepository;

    // Runs a piece of code in a transaction, without @Transactional. It is like
    // "with transaction.atomic():" in Django. We need it to decide exactly how long a transaction
    // stays open.
    @Autowired
    private TransactionTemplate transactionTemplate;

    private ExecutorService threadPool;

    private Long customerId;

    @BeforeEach
    void setUp() {
        threadPool = Executors.newFixedThreadPool(THREADS);
        customerId = customerRepository.save(new Customer("Asha Rao", "asha@example.com")).getId();
    }

    // First stop the threads, so that nobody is still writing while we delete. Then delete the
    // ledger entries before the customer, because the foreign key does not allow it the other way.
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

        // WHY assertSoftly: a normal assertion stops at the first problem. This one checks
        // everything and then reports all problems together, so we see the whole picture.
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

        // Another thread locks the row and keeps its transaction open until we give the signal.
        Future<?> lockHolder = threadPool.submit(
                () -> transactionTemplate.executeWithoutResult(transaction -> {
                    customerRepository.findByIdForUpdate(customerId).orElseThrow();
                    rowIsLocked.countDown();
                    waitFor(releaseTheRow);
                }));

        // "finally" works as in Python: it always runs, so the lock is released even if the test
        // fails.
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

    // Runs the same action once in every thread and returns the exceptions that were thrown.
    // Runnable is Java's type for a function with no parameters and no result.
    private List<Throwable> runInAllThreadsAtOnce(Runnable action) throws Exception {
        // WHY two latches: starting a thread takes a moment, so the first thread could be finished
        // before the last one exists. Every thread first reports that it is ready and then waits
        // for the start signal, like runners at a starting line.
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

    // Waits until the latch opens, but never longer than the time limit.
    private static void waitFor(CountDownLatch latch) {
        try {
            if (!latch.await(MAX_WAIT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Waited too long for another thread");
            }
        } catch (InterruptedException e) {
            // Java makes us handle this one: somebody asked this thread to stop while it was
            // waiting. We pass the request on and end the work.
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Stopped while waiting for another thread", e);
        }
    }

    private long savedBalance() {
        return customerRepository.findById(customerId).orElseThrow().getPointsBalance();
    }

    // Works out the balance from the ledger alone: EARN counts as plus and REDEEM as minus.
    private long ledgerTotal() {
        return pointTransactionRepository.findAll().stream()
                .mapToLong((PointTransaction entry) -> entry.getType() == TransactionType.EARN
                        ? entry.getPoints()
                        : -entry.getPoints())
                .sum();
    }
}
