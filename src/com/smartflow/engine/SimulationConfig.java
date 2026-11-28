package com.smartflow.engine;

import com.smartflow.exception.InvalidConfigurationException;
import com.smartflow.model.Direction;
import com.smartflow.signal.StrategyType;

import java.util.EnumMap;
import java.util.Map;

/**
 * All user-adjustable settings of a simulation run.
 * Setters validate their input and throw {@link InvalidConfigurationException}
 * so that bad values never reach the engine.
 */
public class SimulationConfig {

    public static final double MAX_ARRIVAL_RATE = 40;

    private String name = "Custom scenario";
    private final Map<Direction, Double> arrivalRates = new EnumMap<Direction, Double>(Direction.class);
    private double ambulanceProbability = 0.02;
    private long seed = 2026L;
    private double fixedGreenTime = 20;
    private double minGreen = 6;
    private double maxGreen = 40;
    private int benchmarkMinutes = 30;
    private boolean emergencyPriority = true;
    private StrategyType strategyType = StrategyType.ADAPTIVE;

    public SimulationConfig() {
        for (Direction d : Direction.values()) {
            arrivalRates.put(d, 12.0);
        }
    }

    /** Copy constructor - every benchmark thread gets its own copy. */
    public SimulationConfig(SimulationConfig other) {
        copyFrom(other);
    }

    /** Overwrites every setting of this object with the values of another one. */
    public final void copyFrom(SimulationConfig other) {
        this.name = other.name;
        this.arrivalRates.putAll(other.arrivalRates);
        this.ambulanceProbability = other.ambulanceProbability;
        this.seed = other.seed;
        this.fixedGreenTime = other.fixedGreenTime;
        this.minGreen = other.minGreen;
        this.maxGreen = other.maxGreen;
        this.benchmarkMinutes = other.benchmarkMinutes;
        this.emergencyPriority = other.emergencyPriority;
        this.strategyType = other.strategyType;
    }

    /** Checks the relationships between fields (called after loading a file). */
    public void validate() throws InvalidConfigurationException {
        for (Direction d : Direction.values()) {
            checkRate(d, getArrivalRate(d));
        }
        checkRange("ambulance probability", ambulanceProbability, 0, 0.5);
        checkRange("fixed green time", fixedGreenTime, 5, 120);
        checkRange("minimum green", minGreen, 3, 60);
        checkRange("maximum green", maxGreen, 5, 180);
        if (maxGreen <= minGreen) {
            throw new InvalidConfigurationException("maximum green",
                    "must be larger than the minimum green (" + minGreen + " s)");
        }
        checkRange("benchmark minutes", benchmarkMinutes, 1, 240);
    }

    private static void checkRange(String field, double value, double min, double max)
            throws InvalidConfigurationException {
        if (Double.isNaN(value) || value < min || value > max) {
            throw new InvalidConfigurationException(field,
                    "must be between " + min + " and " + max + " (was " + value + ")");
        }
    }

    private static void checkRate(Direction d, double rate) throws InvalidConfigurationException {
        checkRange("arrival rate " + d.getLabel(), rate, 0, MAX_ARRIVAL_RATE);
    }

    // ------------------------------------------------------------------
    // Getters and validating setters
    // ------------------------------------------------------------------

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = (name == null || name.trim().isEmpty()) ? "Custom scenario" : name.trim();
    }

    public double getArrivalRate(Direction d) {
        Double rate = arrivalRates.get(d);
        return rate == null ? 0 : rate;
    }

    public void setArrivalRate(Direction d, double vehiclesPerMinute) throws InvalidConfigurationException {
        checkRate(d, vehiclesPerMinute);
        arrivalRates.put(d, vehiclesPerMinute);
    }

    /** Used by built-in scenarios whose values are known to be valid. */
    void setArrivalRateUnchecked(Direction d, double vehiclesPerMinute) {
        arrivalRates.put(d, vehiclesPerMinute);
    }

    public double getAmbulanceProbability() {
        return ambulanceProbability;
    }

    public void setAmbulanceProbability(double p) throws InvalidConfigurationException {
        checkRange("ambulance probability", p, 0, 0.5);
        this.ambulanceProbability = p;
    }

    public long getSeed() {
        return seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    public double getFixedGreenTime() {
        return fixedGreenTime;
    }

    public void setFixedGreenTime(double t) throws InvalidConfigurationException {
        checkRange("fixed green time", t, 5, 120);
        this.fixedGreenTime = t;
    }

    public double getMinGreen() {
        return minGreen;
    }

    public void setMinGreen(double t) throws InvalidConfigurationException {
        checkRange("minimum green", t, 3, 60);
        this.minGreen = t;
    }

    public double getMaxGreen() {
        return maxGreen;
    }

    public void setMaxGreen(double t) throws InvalidConfigurationException {
        checkRange("maximum green", t, 5, 180);
        this.maxGreen = t;
    }

    public int getBenchmarkMinutes() {
        return benchmarkMinutes;
    }

    public void setBenchmarkMinutes(int minutes) throws InvalidConfigurationException {
        checkRange("benchmark minutes", minutes, 1, 240);
        this.benchmarkMinutes = minutes;
    }

    public boolean isEmergencyPriority() {
        return emergencyPriority;
    }

    public void setEmergencyPriority(boolean emergencyPriority) {
        this.emergencyPriority = emergencyPriority;
    }

    public StrategyType getStrategyType() {
        return strategyType;
    }

    public void setStrategyType(StrategyType strategyType) {
        if (strategyType != null) {
            this.strategyType = strategyType;
        }
    }

    /** @return total arrivals per minute over all four approaches */
    public double getTotalDemand() {
        double total = 0;
        for (Direction d : Direction.values()) {
            total += getArrivalRate(d);
        }
        return total;
    }
}
