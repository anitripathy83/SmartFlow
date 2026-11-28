package com.smartflow.exception;

/**
 * Thrown when a simulation setting is outside its allowed range,
 * e.g. a negative arrival rate or a minimum green time larger than the maximum.
 */
public class InvalidConfigurationException extends SmartFlowException {

    private static final long serialVersionUID = 1L;

    private final String field;

    public InvalidConfigurationException(String field, String message) {
        super("Invalid value for '" + field + "': " + message);
        this.field = field;
    }

    /** @return name of the setting that failed validation */
    public String getField() {
        return field;
    }
}
