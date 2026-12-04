package com.banking.transaction.web;

/**
 * Another UI operation that changes data is still running.
 * Returned to the browser as HTTP 409.
 */
public class OperationBusyException extends RuntimeException {

    public OperationBusyException() {
        super("Another operation is running. Try again when it has finished.");
    }
}
