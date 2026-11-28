package com.smartflow.signal;

/** The control algorithms the user can pick in the GUI. */
public enum StrategyType {
    FIXED_TIME("Fixed Timer (traditional)"),
    ADAPTIVE("Adaptive (smart sensors)");

    private final String label;

    StrategyType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
