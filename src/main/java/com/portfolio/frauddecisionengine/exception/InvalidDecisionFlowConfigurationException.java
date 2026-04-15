package com.portfolio.frauddecisionengine.exception;

public class InvalidDecisionFlowConfigurationException extends RuntimeException {

    public InvalidDecisionFlowConfigurationException(String message) {
        super(message);
    }

    public InvalidDecisionFlowConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
