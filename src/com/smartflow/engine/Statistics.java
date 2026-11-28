package com.smartflow.engine;

import com.smartflow.model.Direction;
import com.smartflow.model.Vehicle;

import java.util.EnumMap;
import java.util.Map;

/**
 * Collects performance measures while a simulation runs.
 * <p>
 * Delay of a vehicle = actual travel time - the time it would have needed on
 * an empty road. It is the standard measure used by traffic engineers.
 */
public class Statistics {

    private int spawned;
    private int exited;
    private double totalDelay;
    private double maxDelay;
    private int ambulancesExited;
    private double ambulanceDelay;
    private int maxQueue;
    private double queueTimeIntegral;
    private double observedTime;
    private final Map<Direction, Integer> exitedPerDirection = new EnumMap<Direction, Integer>(Direction.class);

    public Statistics() {
        reset();
    }

    public final void reset() {
        spawned = 0;
        exited = 0;
        totalDelay = 0;
        maxDelay = 0;
        ambulancesExited = 0;
        ambulanceDelay = 0;
        maxQueue = 0;
        queueTimeIntegral = 0;
        observedTime = 0;
        for (Direction d : Direction.values()) {
            exitedPerDirection.put(d, 0);
        }
    }

    void recordSpawn() {
        spawned++;
    }

    /** @return the delay of the vehicle in seconds */
    double recordExit(Vehicle v, double travelDistance, double now) {
        double travelTime = now - v.getSpawnTime();
        double delay = Math.max(0, travelTime - v.getFreeFlowTime(travelDistance));
        exited++;
        totalDelay += delay;
        maxDelay = Math.max(maxDelay, delay);
        exitedPerDirection.put(v.getDirection(), exitedPerDirection.get(v.getDirection()) + 1);
        if (v.isEmergency()) {
            ambulancesExited++;
            ambulanceDelay += delay;
        }
        return delay;
    }

    void sampleQueue(int totalWaiting, double dt) {
        maxQueue = Math.max(maxQueue, totalWaiting);
        queueTimeIntegral += totalWaiting * dt;
        observedTime += dt;
    }

    public int getSpawned() {
        return spawned;
    }

    public int getExited() {
        return exited;
    }

    public double getAverageDelay() {
        return exited == 0 ? 0 : totalDelay / exited;
    }

    public double getMaxDelay() {
        return maxDelay;
    }

    public int getAmbulancesExited() {
        return ambulancesExited;
    }

    public double getAverageAmbulanceDelay() {
        return ambulancesExited == 0 ? 0 : ambulanceDelay / ambulancesExited;
    }

    public int getMaxQueue() {
        return maxQueue;
    }

    public double getAverageQueue() {
        return observedTime == 0 ? 0 : queueTimeIntegral / observedTime;
    }

    /** @return vehicles served per minute */
    public double getThroughputPerMinute() {
        return observedTime == 0 ? 0 : exited / (observedTime / 60.0);
    }

    public int getExited(Direction d) {
        return exitedPerDirection.get(d);
    }

    public double getObservedTime() {
        return observedTime;
    }
}
