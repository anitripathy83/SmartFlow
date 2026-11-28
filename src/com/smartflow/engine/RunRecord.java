package com.smartflow.engine;

import com.smartflow.io.Exportable;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Summary of one finished simulation run. Stored in the run history file
 * (Serializable), exported to CSV (Exportable) and sortable by average delay
 * (Comparable) so the best strategy comes first.
 */
public class RunRecord implements Serializable, Exportable, Comparable<RunRecord> {

    private static final long serialVersionUID = 1L;

    private final Date timestamp;
    private final String scenario;
    private final String strategy;
    private final double simulatedMinutes;
    private final int vehiclesServed;
    private final double averageDelay;
    private final double maxDelay;
    private final double averageAmbulanceDelay;
    private final int ambulances;
    private final double throughput;
    private final double averageQueue;
    private final int maxQueue;
    private final int signalSwitches;

    public RunRecord(String scenario, String strategy, Statistics stats, int signalSwitches) {
        this.timestamp = new Date();
        this.scenario = scenario;
        this.strategy = strategy;
        this.simulatedMinutes = stats.getObservedTime() / 60.0;
        this.vehiclesServed = stats.getExited();
        this.averageDelay = stats.getAverageDelay();
        this.maxDelay = stats.getMaxDelay();
        this.averageAmbulanceDelay = stats.getAverageAmbulanceDelay();
        this.ambulances = stats.getAmbulancesExited();
        this.throughput = stats.getThroughputPerMinute();
        this.averageQueue = stats.getAverageQueue();
        this.maxQueue = stats.getMaxQueue();
        this.signalSwitches = signalSwitches;
    }

    @Override
    public int compareTo(RunRecord other) {
        return Double.compare(this.averageDelay, other.averageDelay);
    }

    @Override
    public String[] getCsvHeader() {
        return new String[] {"Timestamp", "Scenario", "Strategy", "Simulated minutes", "Vehicles served",
            "Avg delay (s)", "Max delay (s)", "Ambulances", "Avg ambulance delay (s)",
            "Throughput (veh/min)", "Avg queue", "Max queue", "Signal switches"};
    }

    @Override
    public String[] toCsvRow() {
        return new String[] {getFormattedTimestamp(), scenario, strategy, fmt(simulatedMinutes),
            String.valueOf(vehiclesServed), fmt(averageDelay), fmt(maxDelay), String.valueOf(ambulances),
            fmt(averageAmbulanceDelay), fmt(throughput), fmt(averageQueue), String.valueOf(maxQueue),
            String.valueOf(signalSwitches)};
    }

    private static String fmt(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    public String getFormattedTimestamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(timestamp);
    }

    public Date getTimestamp() {
        return new Date(timestamp.getTime());
    }

    public String getScenario() {
        return scenario;
    }

    public String getStrategy() {
        return strategy;
    }

    public double getSimulatedMinutes() {
        return simulatedMinutes;
    }

    public int getVehiclesServed() {
        return vehiclesServed;
    }

    public double getAverageDelay() {
        return averageDelay;
    }

    public double getMaxDelay() {
        return maxDelay;
    }

    public double getAverageAmbulanceDelay() {
        return averageAmbulanceDelay;
    }

    public int getAmbulances() {
        return ambulances;
    }

    public double getThroughput() {
        return throughput;
    }

    public double getAverageQueue() {
        return averageQueue;
    }

    public int getMaxQueue() {
        return maxQueue;
    }

    public int getSignalSwitches() {
        return signalSwitches;
    }
}
