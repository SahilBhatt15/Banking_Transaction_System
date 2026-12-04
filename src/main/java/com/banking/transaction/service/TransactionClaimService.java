package com.banking.transaction.service;

import com.banking.transaction.model.ClaimOutcome;
import com.banking.transaction.model.Transaction;
import com.banking.transaction.model.TransactionClaimResult;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.ValidatedTransaction;
import com.banking.transaction.repository.TransactionRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Objects;
import java.util.Optional;

/**
 * Claims external transaction IDs so that each ID can produce
 * at most one financial impact (ADR-010, ADR-019 step 1).
 *
 * <p>The claim runs in its own short transaction (REQUIRES_NEW)
 * and commits before any financial work starts. A later rollback
 * of the financial work therefore never releases the claim.
 */
@Service
public class TransactionClaimService {

    private static final Logger log =
            LoggerFactory.getLogger(TransactionClaimService.class);

    private final TransactionRepository transactionRepository;
    private final TransactionTemplate claimTransactionTemplate;

    public TransactionClaimService(
            TransactionRepository transactionRepository,
            PlatformTransactionManager transactionManager) {

        this.transactionRepository = transactionRepository;

        this.claimTransactionTemplate =
                new TransactionTemplate(transactionManager);
        this.claimTransactionTemplate.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.claimTransactionTemplate.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public TransactionClaimResult claim(ValidatedTransaction transaction) {

        Objects.requireNonNull(transaction, "transaction");

        TransactionClaimResult result =
                claimTransactionTemplate.execute(status -> {

                    Optional<Long> claimedId =
                            transactionRepository
                                    .claimTransactionId(transaction);

                    if (claimedId.isPresent()) {
                        return TransactionClaimResult
                                .claimed(claimedId.get());
                    }

                    Transaction existing = transactionRepository
                            .findByTransactionId(
                                    transaction.getTransactionId())
                            .orElseThrow(() -> new IllegalStateException(
                                    "Claim conflict reported but no row "
                                            + "exists for the transaction ID"));

                    return TransactionClaimResult.duplicate(
                            classifyDuplicate(transaction, existing),
                            existing);
                });

        log.info("event=TRANSACTION_CLAIM transactionId={} outcome={} "
                        + "internalId={} existingStatus={}",
                transaction.getTransactionId(),
                result.getOutcome(),
                result.getInternalId(),
                result.getExistingStatus());

        return result;
    }

    private ClaimOutcome classifyDuplicate(ValidatedTransaction request,
                                           Transaction existing) {

        if (!sameRequest(request, existing)) {
            return ClaimOutcome.DUPLICATE_CONFLICT;
        }

        return existing.getStatus() == TransactionStatus.PROCESSING
                ? ClaimOutcome.DUPLICATE_IN_PROGRESS
                : ClaimOutcome.DUPLICATE_COMPLETED;
    }

    /**
     * Compares validated, normalized values only. Raw request text
     * is not compared because it may be sanitized or truncated.
     */
    private boolean sameRequest(ValidatedTransaction request,
                                Transaction existing) {

        return request.getTransactionType().name()
                        .equals(existing.getTransactionType())
                && Objects.equals(request.getSourceAccountNumber(),
                        existing.getRequestedSourceAccount())
                && Objects.equals(request.getDestinationAccountNumber(),
                        existing.getRequestedDestinationAccount())
                && existing.getAmount() != null
                && request.getAmount().compareTo(existing.getAmount()) == 0
                && request.getChannel().name()
                        .equals(existing.getChannel());
    }
}
