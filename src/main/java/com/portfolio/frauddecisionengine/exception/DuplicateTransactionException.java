package com.portfolio.frauddecisionengine.exception;

public class DuplicateTransactionException extends RuntimeException {

    public DuplicateTransactionException(String transactionId) {
        super("Transaction with id '%s' already exists".formatted(transactionId));
    }
}

