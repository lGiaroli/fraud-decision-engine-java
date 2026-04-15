package com.portfolio.frauddecisionengine.exception;

public class TransactionPayloadConflictException extends RuntimeException {

    public TransactionPayloadConflictException(String transactionId) {
        super("Transaction '%s' was already received with a different payload".formatted(transactionId));
    }
}
