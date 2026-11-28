package com.smartflow.exception;

/**
 * Thrown when run history or CSV reports cannot be saved or loaded.
 */
public class DataPersistenceException extends SmartFlowException {

    private static final long serialVersionUID = 1L;

    public DataPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
