package com.banking.transaction.service;

import com.banking.transaction.model.ClaimOutcome;
import com.banking.transaction.model.TransactionClaimResult;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.ValidatedTransaction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the committed transaction ID claim.
 *
 * <p>This class is intentionally NOT @Transactional: the claim
 * commits in its own REQUIRES_NEW transaction, so test rollback
 * cannot undo it. Each test uses a unique ID prefix, and the
 * committed rows are deleted after the database identity has
 * been verified.
 */
@SpringBootTest
@ActiveProfiles("test")
class TransactionClaimServiceTest {

    private static final int CONCURRENT_THREADS = 10;

    @Autowired
    private TransactionClaimService claimService;

    @Autowired
    private TransactionRequestValidator validator;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String idPrefix;

    @BeforeEach
    void setUp() {
        assertTestDatabase();
        idPrefix = "CLAIM-TEST-" + UUID.randomUUID() + "-";
    }

    @AfterEach
    void cleanUp() {
        assertTestDatabase();
        jdbcTemplate.update(
                "DELETE FROM transactions WHERE transaction_id LIKE ?",
                idPrefix + "%"
        );
    }

    @Test
    void shouldClaimNewTransactionIdAndCommitIt() {

        TransactionClaimResult result =
                claimService.claim(deposit("A", "1500.50", "BRANCH"));

        assertEquals(ClaimOutcome.CLAIMED, result.getOutcome());
        assertTrue(result.getInternalId() > 0);
        assertNull(result.getExistingStatus());

        // Visible from a different connection, so it was committed.
        assertEquals("PROCESSING", jdbcTemplate.queryForObject(
                "SELECT status FROM transactions WHERE id = ?",
                String.class,
                result.getInternalId()
        ));
    }

    @Test
    void shouldReportIdenticalDuplicateAsInProgress() {

        TransactionClaimResult first =
                claimService.claim(deposit("A", "1500.50", "BRANCH"));

        TransactionClaimResult second =
                claimService.claim(deposit("A", "1500.50", "BRANCH"));

        assertEquals(ClaimOutcome.DUPLICATE_IN_PROGRESS,
                second.getOutcome());
        assertEquals(first.getInternalId(), second.getInternalId());
        assertEquals(TransactionStatus.PROCESSING,
                second.getExistingStatus());
        assertEquals(1L, rowCount("A"));
    }

    @Test
    void shouldReportIdenticalDuplicateAsCompletedWithOriginalStatus() {

        TransactionClaimResult first =
                claimService.claim(deposit("A", "1500.50", "BRANCH"));

        jdbcTemplate.update(
                """
                UPDATE transactions
                SET status = 'FAILED', processed_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                first.getInternalId()
        );

        TransactionClaimResult second =
                claimService.claim(deposit("A", "1500.50", "BRANCH"));

        assertEquals(ClaimOutcome.DUPLICATE_COMPLETED,
                second.getOutcome());
        assertEquals(TransactionStatus.FAILED,
                second.getExistingStatus());
        assertEquals(1L, rowCount("A"));
    }

    @Test
    void shouldTreatNormalizedEquivalentRequestAsIdentical() {

        claimService.claim(deposit("A", "1500.50", "BRANCH"));

        ValidatedTransaction equivalent = validator.validate(
                new TransactionRequest(
                        " " + idPrefix + "A ", " deposit ", null,
                        " CLAIM-ACC-001 ", "1500.5", "branch"
                )
        );

        assertEquals(ClaimOutcome.DUPLICATE_IN_PROGRESS,
                claimService.claim(equivalent).getOutcome());
    }

    @Test
    void shouldReportConflictWhenAmountDiffers() {

        claimService.claim(deposit("A", "1500.50", "BRANCH"));

        TransactionClaimResult conflict =
                claimService.claim(deposit("A", "7000.00", "BRANCH"));

        assertEquals(ClaimOutcome.DUPLICATE_CONFLICT,
                conflict.getOutcome());

        // The original row must remain unchanged.
        assertEquals(0, new BigDecimal("1500.50").compareTo(
                jdbcTemplate.queryForObject(
                        "SELECT amount FROM transactions "
                                + "WHERE transaction_id = ?",
                        BigDecimal.class,
                        idPrefix + "A"
                )));
        assertEquals(1L, rowCount("A"));
    }

    @Test
    void shouldReportConflictWhenChannelDiffers() {

        claimService.claim(deposit("A", "1500.50", "BRANCH"));

        assertEquals(ClaimOutcome.DUPLICATE_CONFLICT,
                claimService.claim(deposit("A", "1500.50", "ATM"))
                        .getOutcome());
    }

    @Test
    void shouldReportConflictWhenTypeAndAccountsDiffer() {

        claimService.claim(deposit("A", "1500.50", "BRANCH"));

        ValidatedTransaction withdrawal = validator.validate(
                new TransactionRequest(
                        idPrefix + "A", "WITHDRAWAL", "CLAIM-ACC-001",
                        null, "1500.50", "BRANCH"
                )
        );

        assertEquals(ClaimOutcome.DUPLICATE_CONFLICT,
                claimService.claim(withdrawal).getOutcome());
    }

    @RepeatedTest(5)
    void shouldAllowExactlyOneClaimUnderConcurrency() throws Exception {

        ValidatedTransaction request = deposit("C", "500.00", "ATM");

        ExecutorService executor =
                Executors.newFixedThreadPool(CONCURRENT_THREADS);
        CountDownLatch ready = new CountDownLatch(CONCURRENT_THREADS);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<TransactionClaimResult>> futures =
                    new ArrayList<>();

            for (int i = 0; i < CONCURRENT_THREADS; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    assertTrue(start.await(10, TimeUnit.SECONDS));
                    return claimService.claim(request);
                }));
            }

            assertTrue(ready.await(10, TimeUnit.SECONDS),
                    "Worker threads did not start in time");
            start.countDown();

            int claimed = 0;
            int inProgress = 0;

            for (Future<TransactionClaimResult> future : futures) {
                ClaimOutcome outcome =
                        future.get(30, TimeUnit.SECONDS).getOutcome();

                if (outcome == ClaimOutcome.CLAIMED) {
                    claimed++;
                } else if (outcome == ClaimOutcome.DUPLICATE_IN_PROGRESS) {
                    inProgress++;
                } else {
                    fail("Unexpected claim outcome: " + outcome);
                }
            }

            assertEquals(1, claimed);
            assertEquals(CONCURRENT_THREADS - 1, inProgress);
            assertEquals(1L, rowCount("C"));

        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    private ValidatedTransaction deposit(String idSuffix,
                                         String amount,
                                         String channel) {

        return validator.validate(new TransactionRequest(
                idPrefix + idSuffix, "DEPOSIT", null,
                "CLAIM-ACC-001", amount, channel
        ));
    }

    private long rowCount(String idSuffix) {

        Long rows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transactions WHERE transaction_id = ?",
                Long.class,
                idPrefix + idSuffix
        );

        return rows == null ? 0L : rows;
    }

    private void assertTestDatabase() {

        assertEquals("banking_test_db", jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class));

        assertEquals("banking_test_user", jdbcTemplate.queryForObject(
                "SELECT current_user", String.class));
    }
}
