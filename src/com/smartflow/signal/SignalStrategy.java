package com.smartflow.signal;

import com.smartflow.model.Axis;

/**
 * Contract for every traffic-signal control algorithm (Strategy pattern).
 * <p>
 * The {@link SignalController} calls {@link #decide} on every simulation
 * step while an axis is green. New algorithms can be plugged in without
 * changing any other class.
 */
public interface SignalStrategy {

    /** @return name shown in the user interface and reports */
    String getName();

    /**
     * @param currentGreen axis that currently has a green light
     * @param timeInGreen  seconds since that green started
     * @param snapshot     current sensor readings
     * @return whether to keep or end the current green
     */
    Decision decide(Axis currentGreen, double timeInGreen, TrafficSnapshot snapshot);

    /** @return short explanation of how the algorithm works (default: none) */
    default String getDescription() {
        return "";
    }

    /** Called when the simulation is reset; stateful strategies can clear themselves. */
    default void reset() {
        // stateless strategies need nothing
    }
}
