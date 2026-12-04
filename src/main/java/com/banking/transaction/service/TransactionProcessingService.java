package com.banking.transaction.service;

import com.banking.transaction.exception.AccountFrozenException;
import com.banking.transaction.exception.AccountInactiveException;
import com.banking.transaction.exception.KycPendingException;
import com.banking.transaction.exception.AccountNotFoundException;
import com.banking.transaction.exception.BalanceLimitExceededException;
import com.banking.transaction.exception.BankingException;
import com.banking.transaction.exception.InsufficientBalanceException;
import com.banking.transaction.exception.InvalidTransactionException;
import com.banking.transaction.model.Account;
import com.banking.transaction.model.AccountStatus;
import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.FailedTransaction;
import com.banking.transaction.model.KycStatus;
import com.banking.transaction.model.TransactionClaimResult;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.ValidatedTransaction;
import com.banking.transaction.repository.AccountRepository;
import com.banking.transaction.repository.FailedTransactionRepository;
import com.banking.transaction.repository.TransactionAuditRepository;
import com.banking.transaction.repository.TransactionRepository;
import com.banking.transaction.util.MonetaryConstants;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import static com.banking.transaction.util.LogMasking.maskAccount;

/**
 * Processes validated banking transactions (ADR-007, ADR-008, ADR-019).
 *
 * <p>Flow:
 * <ol>
 *   <li>Claim the transaction ID in its own committed transaction.</li>
 *   <li>Run the financial work in one transaction: lock accounts with
 *       SELECT FOR UPDATE, apply business rules, update balances,
 *       mark SUCCESS and write the audit row, then commit.</li>
 *   <li>If the financial work throws, it is rolled back completely.
 *       The FAILED status, failure row and audit row are then
 *       recorded in a separate transaction.</li>
 * </ol>
 *
 * <p>SUCCESS is returned only after the financial transaction has
 * committed. Status mapping follows ADR-018.
 */
@Service
public class TransactionProcessingService {

    private static final Logger log =
            LoggerFactory.getLogger(TransactionProcessingService.class);

    static final String EVENT_COMPLETED = "TRANSACTION_COMPLETED";
    private static final int MAX_THREAD_NAME_LENGTH = 100;

    private static final int MAX_RECORDED_ID_LENGTH = 100;

    private final TransactionRequestValidator validator;
    private final TransactionClaimService claimService;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionAuditRepository auditRepository;
    private final FailedTransactionRepository failedTransactionRepository;
    private final TransactionTemplate financialTransactionTemplate;
    private final TransactionTemplate outcomeTransactionTemplate;

    public TransactionProcessingService(
            TransactionRequestValidator validator,
            TransactionClaimService claimService,
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            TransactionAuditRepository auditRepository,
            FailedTransactionRepository failedTransactionRepository,
            PlatformTransactionManager transactionManager) {

        this.validator = validator;
        this.claimService = claimService;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.auditRepository = auditRepository;
        this.failedTransactionRepository = failedTransactionRepository;
        this.financialTransactionTemplate =
                newTransactionTemplate(transactionManager);
        this.outcomeTransactionTemplate =
                newTransactionTemplate(transactionManager);
    }

    /**
     * Main entry point for raw requests. It validates the request and
     * then processes it. Invalid input is recorded as REJECTED with the
     * validation error category (ADR-018). The rejected request does
     * not claim its transaction ID (ADR-020).
     */
    public TransactionResult processRequest(TransactionRequest request) {

        long startNanos = System.nanoTime();
        ValidatedTransaction validated;

        try {
            validated = validator.validate(request);

        } catch (InvalidTransactionException exception) {
            return recordRejection(request, exception, startNanos);
        }

        return process(validated);
    }

    /**
     * Processes a request that has already been validated.
     */
    public TransactionResult process(ValidatedTransaction transaction) {

        Objects.requireNonNull(transaction, "transaction");
        long startNanos = System.nanoTime();

        TransactionClaimResult claim = claimService.claim(transaction);

        if (!claim.isClaimed()) {
            return duplicateResult(transaction, claim, startNanos);
        }

        long internalId = claim.getInternalId();

        try {
            financialTransactionTemplate.executeWithoutResult(status -> {
                switch (transaction.getTransactionType()) {
                    case DEPOSIT -> executeDeposit(
                            internalId, transaction, startNanos);
                    case WITHDRAWAL -> executeWithdrawal(
                            internalId, transaction, startNanos);
                    case TRANSFER -> executeTransfer(
                            internalId, transaction, startNanos);
                }
            });

        } catch (BankingException exception) {
            return recordFailure(internalId, transaction,
                    exception.getErrorCategory(),
                    exception.getMessage(), startNanos);

        } catch (DataAccessException | TransactionException exception) {
            log.error("event=TRANSACTION_DATABASE_ERROR transactionId={} "
                            + "internalId={}",
                    transaction.getTransactionId(), internalId, exception);
            return recordFailure(internalId, transaction,
                    ErrorCategory.DATABASE_ERROR,
                    "Database error; transaction rolled back", startNanos);

        } catch (RuntimeException exception) {
            log.error("event=TRANSACTION_INTERNAL_ERROR transactionId={} "
                            + "internalId={}",
                    transaction.getTransactionId(), internalId, exception);
            return recordFailure(internalId, transaction,
                    ErrorCategory.INTERNAL_ERROR,
                    "Internal error; transaction rolled back", startNanos);
        }

        long durationMs = elapsedMs(startNanos);

        log.info("event={} transactionId={} type={} sourceAccount={} "
                        + "destinationAccount={} channel={} amount={} "
                        + "status=SUCCESS durationMs={}",
                EVENT_COMPLETED, transaction.getTransactionId(),
                transaction.getTransactionType(),
                maskAccount(transaction.getSourceAccountNumber()),
                maskAccount(transaction.getDestinationAccountNumber()),
                transaction.getChannel(), transaction.getAmount(),
                durationMs);

        return new TransactionResult(transaction.getTransactionId(),
                TransactionStatus.SUCCESS, null,
                "Transaction completed successfully", durationMs, false);
    }

    /** Runs inside the financial transaction. Any exception rolls back. */
    private void executeDeposit(long internalId,
                                ValidatedTransaction transaction,
                                long startNanos) {

        String accountNumber = transaction.getDestinationAccountNumber();
        Account account = lockAccount(resolveAccountId(accountNumber));
        requireCanCredit(account);

        BigDecimal newBalance =
                account.getBalance().add(transaction.getAmount());

        if (newBalance.compareTo(
                MonetaryConstants.MAX_ACCOUNT_BALANCE) > 0) {
            throw new BalanceLimitExceededException(
                    accountNumber, newBalance);
        }

        requireOneRow(accountRepository.updateBalance(
                account.getAccountId(), newBalance), "account balance");

        requireOneRow(transactionRepository.updateValidatedDetails(
                internalId, transaction, null, account.getAccountId()),
                "transaction details");

        requireOneRow(transactionRepository.updateFinalStatus(
                internalId, TransactionStatus.SUCCESS),
                "transaction status");

        auditRepository.insertAudit(internalId, EVENT_COMPLETED,
                threadName(), TransactionStatus.SUCCESS.name(),
                elapsedMs(startNanos),
                "Deposit completed; new balance recorded");
    }

    /**
     * Runs inside the financial transaction. The balance check uses the
     * locked row, so concurrent withdrawals are serialized and the
     * balance can never go negative.
     */
    private void executeWithdrawal(long internalId,
                                   ValidatedTransaction transaction,
                                   long startNanos) {

        String accountNumber = transaction.getSourceAccountNumber();
        Account account = lockAccount(resolveAccountId(accountNumber));
        requireCanDebit(account);

        if (account.getBalance().compareTo(transaction.getAmount()) < 0) {
            throw new InsufficientBalanceException(accountNumber,
                    account.getBalance(), transaction.getAmount());
        }

        BigDecimal newBalance =
                account.getBalance().subtract(transaction.getAmount());

        requireOneRow(accountRepository.updateBalance(
                account.getAccountId(), newBalance), "account balance");

        requireOneRow(transactionRepository.updateValidatedDetails(
                internalId, transaction, account.getAccountId(), null),
                "transaction details");

        requireOneRow(transactionRepository.updateFinalStatus(
                internalId, TransactionStatus.SUCCESS),
                "transaction status");

        auditRepository.insertAudit(internalId, EVENT_COMPLETED,
                threadName(), TransactionStatus.SUCCESS.name(),
                elapsedMs(startNanos),
                "Withdrawal completed; new balance recorded");
    }

    /**
     * Runs inside the financial transaction. Debit and credit commit or
     * roll back together.
     *
     * <p>Both rows are locked in ascending account_id order (ADR-009),
     * whatever the transfer direction. Concurrent transfers A to B and
     * B to A therefore request the locks in the same order, so neither
     * can hold one lock while waiting for the other.
     */
    private void executeTransfer(long internalId,
                                 ValidatedTransaction transaction,
                                 long startNanos) {

        String sourceNumber = transaction.getSourceAccountNumber();
        String destinationNumber = transaction.getDestinationAccountNumber();

        long sourceId = resolveAccountId(sourceNumber);
        long destinationId = resolveAccountId(destinationNumber);

        Account firstLocked =
                lockAccount(Math.min(sourceId, destinationId));
        Account secondLocked =
                lockAccount(Math.max(sourceId, destinationId));

        Account source = firstLocked.getAccountId() == sourceId
                ? firstLocked : secondLocked;
        Account destination = firstLocked.getAccountId() == sourceId
                ? secondLocked : firstLocked;

        requireCanDebit(source);
        requireCanCredit(destination);

        if (source.getBalance().compareTo(transaction.getAmount()) < 0) {
            throw new InsufficientBalanceException(sourceNumber,
                    source.getBalance(), transaction.getAmount());
        }

        BigDecimal newDestinationBalance =
                destination.getBalance().add(transaction.getAmount());

        if (newDestinationBalance.compareTo(
                MonetaryConstants.MAX_ACCOUNT_BALANCE) > 0) {
            throw new BalanceLimitExceededException(
                    destinationNumber, newDestinationBalance);
        }

        requireOneRow(accountRepository.updateBalance(sourceId,
                source.getBalance().subtract(transaction.getAmount())),
                "source account balance");

        requireOneRow(accountRepository.updateBalance(destinationId,
                newDestinationBalance), "destination account balance");

        requireOneRow(transactionRepository.updateValidatedDetails(
                internalId, transaction, sourceId, destinationId),
                "transaction details");

        requireOneRow(transactionRepository.updateFinalStatus(
                internalId, TransactionStatus.SUCCESS),
                "transaction status");

        auditRepository.insertAudit(internalId, EVENT_COMPLETED,
                threadName(), TransactionStatus.SUCCESS.name(),
                elapsedMs(startNanos),
                "Transfer completed; both balances recorded");
    }

    /** Non-locking lookup used only to find the internal ID. */
    private long resolveAccountId(String accountNumber) {

        return accountRepository
                .findByAccountNumber(accountNumber)
                .orElseThrow(() ->
                        new AccountNotFoundException(accountNumber))
                .getAccountId();
    }

    private Account lockAccount(long accountId) {

        long lockStart = System.nanoTime();

        Account locked = accountRepository
                .findByIdForUpdate(accountId)
                .orElseThrow(() -> new IllegalStateException(
                        "Account disappeared before locking: " + accountId));

        // DEBUG: lock wait time shows contention on hot accounts.
        log.debug("event=ACCOUNT_LOCKED accountId={} waitMs={}",
                accountId, elapsedMs(lockStart));

        return locked;
    }

    /*
     * Account rules, checked on the locked row so that they reflect the
     * current committed state (ADR-027):
     *
     *   status / KYC        debit (money out)   credit (money in)
     *   ACTIVE, VERIFIED    allowed             allowed
     *   INACTIVE            ACCOUNT_INACTIVE    ACCOUNT_INACTIVE
     *   FROZEN              ACCOUNT_FROZEN      allowed
     *   KYC PENDING         KYC_PENDING         allowed
     */

    private static void requireCanDebit(Account account) {

        String number = account.getAccountNumber();

        switch (account.getStatus()) {
            case INACTIVE -> throw new AccountInactiveException(number);
            case FROZEN -> throw new AccountFrozenException(number);
            case ACTIVE -> { }
        }
        if (account.getCustomerKycStatus() == null) {
            throw new IllegalStateException(
                    "KYC status not loaded for account " + number);
        }
        if (account.getCustomerKycStatus() == KycStatus.PENDING) {
            throw new KycPendingException(number);
        }
    }

    private static void requireCanCredit(Account account) {

        if (account.getStatus() == AccountStatus.INACTIVE) {
            throw new AccountInactiveException(account.getAccountNumber());
        }
    }

    /**
     * Records a FAILED outcome after the financial transaction has
     * rolled back. If recording itself fails, the financial rollback
     * still holds. The row then stays PROCESSING and needs
     * reconciliation (KNOWN_ISSUES RISK-007).
     */
    private TransactionResult recordFailure(long internalId,
                                            ValidatedTransaction transaction,
                                            ErrorCategory category,
                                            String reason,
                                            long startNanos) {

        long durationMs = elapsedMs(startNanos);

        try {
            outcomeTransactionTemplate.executeWithoutResult(status -> {
                requireOneRow(transactionRepository.updateFinalStatus(
                        internalId, TransactionStatus.FAILED),
                        "transaction status");
                failedTransactionRepository.insertFailure(
                        internalId, category, reason);
                auditRepository.insertAudit(internalId, EVENT_COMPLETED,
                        threadName(), TransactionStatus.FAILED.name(),
                        durationMs, reason);
            });

        } catch (RuntimeException recordingException) {
            log.error("event=FAILURE_RECORDING_ERROR transactionId={} "
                            + "internalId={} errorCategory={}",
                    transaction.getTransactionId(), internalId, category,
                    recordingException);
        }

        // The reason text can contain the full account number and the
        // balance, so it is stored in failed_transactions but not logged.
        log.warn("event={} transactionId={} type={} sourceAccount={} "
                        + "destinationAccount={} channel={} amount={} "
                        + "status=FAILED errorCategory={} durationMs={}",
                EVENT_COMPLETED, transaction.getTransactionId(),
                transaction.getTransactionType(),
                maskAccount(transaction.getSourceAccountNumber()),
                maskAccount(transaction.getDestinationAccountNumber()),
                transaction.getChannel(), transaction.getAmount(),
                category, durationMs);

        return new TransactionResult(transaction.getTransactionId(),
                TransactionStatus.FAILED, category, reason,
                durationMs, false);
    }

    /**
     * Records a validation rejection in its own transaction. No account
     * is read or locked. If recording fails, the request is still
     * reported as REJECTED because it had no financial effect.
     */
    private TransactionResult recordRejection(TransactionRequest request,
                                              InvalidTransactionException
                                                      exception,
                                              long startNanos) {

        ErrorCategory category = exception.getErrorCategory();
        String rawId = request == null
                ? null
                : TransactionRepository.sanitizeForRecord(
                        request.getTransactionId(), MAX_RECORDED_ID_LENGTH);
        String reason = exception.getMessage()
                + " [requested transaction ID: " + rawId + "]";
        long durationMs = elapsedMs(startNanos);

        try {
            outcomeTransactionTemplate.executeWithoutResult(status -> {
                long internalId =
                        transactionRepository.insertRejectedTransaction(request);
                failedTransactionRepository.insertFailure(
                        internalId, category, reason);
                auditRepository.insertAudit(internalId, EVENT_COMPLETED,
                        threadName(), TransactionStatus.REJECTED.name(),
                        durationMs, reason);
            });

        } catch (RuntimeException recordingException) {
            log.error("event=REJECTION_RECORDING_ERROR transactionId={} "
                            + "errorCategory={}",
                    rawId, category, recordingException);
        }

        // Validation messages contain no account numbers or balances.
        log.warn("event={} transactionId={} sourceAccount={} "
                        + "destinationAccount={} status=REJECTED "
                        + "errorCategory={} reason=\"{}\" durationMs={}",
                EVENT_COMPLETED, rawId,
                maskAccount(request == null
                        ? null : request.getSourceAccountNumber()),
                maskAccount(request == null
                        ? null : request.getDestinationAccountNumber()),
                category, exception.getMessage(), durationMs);

        return new TransactionResult(rawId, TransactionStatus.REJECTED,
                category, exception.getMessage(), durationMs, false);
    }

    private TransactionResult duplicateResult(
            ValidatedTransaction transaction,
            TransactionClaimResult claim,
            long startNanos) {

        long durationMs = elapsedMs(startNanos);

        TransactionResult result = switch (claim.getOutcome()) {

            case DUPLICATE_CONFLICT -> new TransactionResult(
                    transaction.getTransactionId(),
                    TransactionStatus.REJECTED,
                    ErrorCategory.DUPLICATE_TRANSACTION,
                    "Transaction ID already used with different details",
                    durationMs, true);

            case DUPLICATE_IN_PROGRESS -> new TransactionResult(
                    transaction.getTransactionId(),
                    TransactionStatus.REJECTED,
                    ErrorCategory.DUPLICATE_TRANSACTION,
                    "Original transaction is still in progress",
                    durationMs, true);

            case DUPLICATE_COMPLETED -> new TransactionResult(
                    transaction.getTransactionId(),
                    claim.getExistingStatus(),
                    originalErrorCategory(claim),
                    "Duplicate request; original outcome replayed",
                    durationMs, true);

            case CLAIMED -> throw new IllegalStateException(
                    "A claimed transaction is not a duplicate");
        };

        log.info("event=DUPLICATE_TRANSACTION transactionId={} type={} "
                        + "sourceAccount={} destinationAccount={} outcome={} "
                        + "status={} errorCategory={} durationMs={}",
                transaction.getTransactionId(),
                transaction.getTransactionType(),
                maskAccount(transaction.getSourceAccountNumber()),
                maskAccount(transaction.getDestinationAccountNumber()),
                claim.getOutcome(), result.getStatus(),
                result.getErrorCategory(), durationMs);

        return result;
    }

    private ErrorCategory originalErrorCategory(TransactionClaimResult claim) {

        if (claim.getExistingStatus() == TransactionStatus.SUCCESS) {
            return null;
        }

        List<FailedTransaction> failures = failedTransactionRepository
                .findByTransactionId(claim.getInternalId());

        return failures.isEmpty()
                ? null
                : failures.get(failures.size() - 1).getErrorCategory();
    }

    private static TransactionTemplate newTransactionTemplate(
            PlatformTransactionManager transactionManager) {

        TransactionTemplate template =
                new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        template.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED);
        return template;
    }

    private static void requireOneRow(int updatedRows, String target) {
        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "Expected to update exactly one " + target
                            + " row but updated " + updatedRows);
        }
    }

    private static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    private static String threadName() {
        String name = Thread.currentThread().getName();
        return name.length() <= MAX_THREAD_NAME_LENGTH
                ? name
                : name.substring(0, MAX_THREAD_NAME_LENGTH);
    }
}
