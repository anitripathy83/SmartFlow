package com.smartflow.signal;

import com.smartflow.model.Axis;

/**
 * Partial implementation shared by the concrete strategies.
 * <p>
 * It enforces a safety rule every algorithm must respect - a green phase is
 * never shorter than {@code minGreen} seconds - and then delegates to the
 * subclass ({@link #evaluate}). This is the Template Method pattern.
 */
public abstract class AbstractSignalStrategy implements SignalStrategy {

    private final String name;
    protected final double minGreen;

    protected AbstractSignalStrategy(String name, double minGreen) {
        if (minGreen <= 0) {
            throw new IllegalArgumentException("Minimum green must be positive");
        }
        this.name = name;
        this.minGreen = minGreen;
    }

    @Override
    public final Decision decide(Axis currentGreen, double timeInGreen, TrafficSnapshot snapshot) {
        if (timeInGreen < minGreen) {
            return Decision.HOLD; // safety: pedestrians and drivers need a minimum green
        }
        return evaluate(currentGreen, timeInGreen, snapshot);
    }

    /** Algorithm-specific part of the decision, called after the minimum green. */
    protected abstract Decision evaluate(Axis currentGreen, double timeInGreen, TrafficSnapshot snapshot);

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return getName();
    }
}
