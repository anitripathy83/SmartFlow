package com.smartflow.signal;

/** Stages the controller cycles through for the axis that currently has right of way. */
public enum SignalStage {
    GREEN("Green"),
    YELLOW("Yellow"),
    ALL_RED("All-red clearance");

    private final String label;

    SignalStage(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
