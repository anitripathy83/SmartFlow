package com.smartflow.exception;

/**
 * Base class of every checked exception thrown by SmartFlow.
 * All application-specific exceptions inherit from this class, so callers
 * can catch them individually or all together.
 */
public class SmartFlowException extends Exception {

    private static final long serialVersionUID = 1L;

    public SmartFlowException(String message) {
        super(message);
    }

    public SmartFlowException(String message, Throwable cause) {
        super(message, cause);
    }
}
