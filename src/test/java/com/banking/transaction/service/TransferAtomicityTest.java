package com.banking.transaction.service;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.repository.AccountRepository;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

/**
 * Proves transfer atomicity after a partial write: the debit is
 * executed, then the credit fails. The whole financial transaction
 * must roll back, leaving both balances unchanged.
 *
 * <p>Uses a Mockito spy so the real repository runs for every other
 * call. This class gets its own Spring context.
 */
class TransferAtomicityTest extends ProcessingIntegrationTestSupport {

    @MockitoSpyBean
    private AccountRepository accountRepository;

    @Test
    void shouldRollBackDebitWhenCreditFails() {

        String source = createAccount("S", "1000.00", "ACTIVE");
        String destination = createAccount("D", "500.00", "ACTIVE");

        long sourceId = accountId(source);
        long destinationId = accountId(destination);

        // The @Transactional proxy wraps the spy. Stub and verify on the
        // spy itself so the calls bypass the MANDATORY propagation check.
        AccountRepository spy =
                AopTestUtils.getUltimateTargetObject(accountRepository);

        doThrow(new DataIntegrityViolationException(
                "Simulated credit failure"))
                .when(spy)
                .updateBalance(eq(destinationId), any(BigDecimal.class));

        TransactionResult result = processingService.process(
                transfer("1", source, destination, "300.00"));

        // The debit really was executed before the failure.
        verify(spy).updateBalance(
                sourceId, new BigDecimal("700.00"));

        assertFailed(result, "1", ErrorCategory.DATABASE_ERROR);
        assertBalance(source, "1000.00");
        assertBalance(destination, "500.00");
    }

    private long accountId(String accountNumber) {

        Long id = jdbcTemplate.queryForObject(
                "SELECT account_id FROM accounts WHERE account_number = ?",
                Long.class, accountNumber);

        return id == null ? -1L : id;
    }
}
