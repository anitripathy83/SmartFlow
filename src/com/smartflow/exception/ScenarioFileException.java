package com.smartflow.exception;

/**
 * Thrown when a scenario (.sflow) file cannot be read, written or parsed.
 * Carries the line number of the offending line when the problem is a parse error.
 */
public class ScenarioFileException extends SmartFlowException {

    private static final long serialVersionUID = 1L;

    private final int lineNumber;

    public ScenarioFileException(String message, Throwable cause) {
        super(message, cause);
        this.lineNumber = -1;
    }

    public ScenarioFileException(String message, int lineNumber) {
        super("Line " + lineNumber + ": " + message);
        this.lineNumber = lineNumber;
    }

    public ScenarioFileException(String message, int lineNumber, Throwable cause) {
        super("Line " + lineNumber + ": " + message, cause);
        this.lineNumber = lineNumber;
    }

    /** @return the line that failed to parse, or -1 if not a parse error */
    public int getLineNumber() {
        return lineNumber;
    }
}
