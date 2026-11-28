package com.smartflow.engine;

import com.smartflow.model.Direction;

/**
 * Ready-made traffic patterns for demonstrations.
 * Arrival rates are vehicles per minute for North, South, East and West.
 */
public enum Scenario {
    BALANCED("Balanced traffic", 12, 12, 12, 12),
    MORNING_RUSH("Morning rush (N-S heavy)", 22, 19, 6, 5),
    EVENING_RUSH("Evening rush (E-W heavy)", 6, 7, 20, 23),
    LATE_NIGHT("Late night (light traffic)", 3, 2, 4, 3),
    STADIUM_EVENT("Stadium event (East surge)", 8, 7, 28, 8);

    private final String label;
    private final double[] rates;

    Scenario(String label, double north, double south, double east, double west) {
        this.label = label;
        this.rates = new double[] {north, south, east, west};
    }

    public String getLabel() {
        return label;
    }

    /** @return arrival rate in vehicles per minute for one approach */
    public double getRate(Direction d) {
        return rates[d.ordinal()];
    }

    /** Builds a complete configuration for this scenario using default timings. */
    public SimulationConfig toConfig() {
        SimulationConfig config = new SimulationConfig();
        config.setName(label);
        for (Direction d : Direction.values()) {
            config.setArrivalRateUnchecked(d, getRate(d));
        }
        return config;
    }

    @Override
    public String toString() {
        return label;
    }
}
