package com.smartflow.engine;

import com.smartflow.model.Ambulance;
import com.smartflow.model.Axis;
import com.smartflow.model.Direction;
import com.smartflow.model.Lane;
import com.smartflow.model.Vehicle;
import com.smartflow.model.VehicleFactory;
import com.smartflow.signal.Decision;
import com.smartflow.signal.SignalController;
import com.smartflow.signal.SignalStage;
import com.smartflow.signal.SignalStrategy;
import com.smartflow.signal.TrafficSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The heart of SmartFlow: a fixed-time-step traffic simulation that is
 * completely independent of the user interface (Model in MVC). The GUI and
 * the headless benchmark both drive the same engine.
 * <p>
 * Random arrivals use a seeded {@link Random}, and the same number of random
 * numbers is drawn every step, so two engines with the same seed see exactly
 * the same traffic - this makes strategy comparisons fair.
 */
public class SimulationEngine {

    /** Length of one simulation step in seconds. */
    public static final double STEP = 0.05;

    private final SimulationConfig config;
    private final SignalController controller;
    private final Map<Direction, Lane> lanes = new EnumMap<Direction, Lane>(Direction.class);
    private final Statistics statistics = new Statistics();
    private final List<SimulationListener> listeners = new CopyOnWriteArrayList<SimulationListener>();

    private Random random;
    private double time;
    private double accumulator;

    public SimulationEngine(SimulationConfig config, SignalStrategy strategy) {
        if (config == null) {
            throw new IllegalArgumentException("Config must not be null");
        }
        this.config = config;
        this.controller = new SignalController(strategy);
        for (Direction d : Direction.values()) {
            lanes.put(d, new Lane(d));
        }
        this.random = new Random(config.getSeed());
    }

    // ------------------------------------------------------------------
    // Time stepping
    // ------------------------------------------------------------------

    /** Advances the simulation by an arbitrary amount of time (split into fixed steps). */
    public void advance(double seconds) {
        accumulator += seconds;
        while (accumulator >= STEP) {
            step();
            accumulator -= STEP;
        }
    }

    /** Runs one fixed step of {@link #STEP} seconds. */
    public void step() {
        time += STEP;
        spawnArrivals();

        TrafficSnapshot snapshot = takeSnapshot();
        Axis axisBefore = controller.getGreenAxis();
        SignalStage stageBefore = controller.getStage();

        Decision decision = controller.tick(STEP, snapshot);
        if (decision == Decision.EMERGENCY_SWITCH) {
            fireEmergency(findEmergencyDirection(axisBefore.other()));
        }
        if (controller.getStage() != stageBefore || controller.getGreenAxis() != axisBefore) {
            for (SimulationListener l : listeners) {
                l.onStageChanged(time, controller.getGreenAxis(), controller.getStage());
            }
        }

        for (Lane lane : lanes.values()) {
            List<Vehicle> exited = lane.update(STEP, controller.getLight(lane.getDirection()));
            for (Vehicle v : exited) {
                double delay = statistics.recordExit(v, Lane.travelDistance(v), time);
                for (SimulationListener l : listeners) {
                    l.onVehicleExited(time, v, delay);
                }
            }
        }
        statistics.sampleQueue(snapshot.getTotalWaiting(), STEP);
    }

    /** Poisson arrivals: each step a vehicle arrives with probability rate * dt. */
    private void spawnArrivals() {
        for (Direction d : Direction.values()) {
            double arrivalDraw = random.nextDouble();
            double typeDraw = random.nextDouble();
            double probability = config.getArrivalRate(d) / 60.0 * STEP;
            if (arrivalDraw < probability) {
                Vehicle v = VehicleFactory.create(typeDraw, config.getAmbulanceProbability(), d, time);
                addVehicle(v);
            }
        }
    }

    /** Lets the user dispatch an ambulance manually (demo button). */
    public Vehicle spawnAmbulance(Direction direction) {
        Vehicle v = new Ambulance(direction, time);
        addVehicle(v);
        return v;
    }

    private void addVehicle(Vehicle v) {
        lanes.get(v.getDirection()).enqueue(v);
        statistics.recordSpawn();
        for (SimulationListener l : listeners) {
            l.onVehicleSpawned(time, v);
        }
    }

    /** Reads all lane sensors into an immutable snapshot. */
    public TrafficSnapshot takeSnapshot() {
        Map<Direction, Integer> waiting = new EnumMap<Direction, Integer>(Direction.class);
        Map<Direction, Integer> approaching = new EnumMap<Direction, Integer>(Direction.class);
        Map<Direction, Boolean> emergency = new EnumMap<Direction, Boolean>(Direction.class);
        for (Lane lane : lanes.values()) {
            waiting.put(lane.getDirection(), lane.getWaitingCount());
            approaching.put(lane.getDirection(), lane.getApproachingCount());
            emergency.put(lane.getDirection(), lane.hasEmergencyApproaching());
        }
        return new TrafficSnapshot(waiting, approaching, emergency);
    }

    private Direction findEmergencyDirection(Axis axis) {
        for (Direction d : Direction.values()) {
            if (d.getAxis() == axis && lanes.get(d).hasEmergencyApproaching()) {
                return d;
            }
        }
        return null;
    }

    private void fireEmergency(Direction d) {
        if (d == null) {
            return;
        }
        for (SimulationListener l : listeners) {
            l.onEmergencyPreemption(time, d);
        }
    }

    /** Clears all vehicles and statistics and restarts the random sequence. */
    public void reset() {
        for (Lane lane : lanes.values()) {
            lane.clear();
        }
        statistics.reset();
        controller.reset();
        random = new Random(config.getSeed());
        time = 0;
        accumulator = 0;
        for (SimulationListener l : listeners) {
            l.onReset();
        }
    }

    // ------------------------------------------------------------------
    // Observers
    // ------------------------------------------------------------------

    public void addListener(SimulationListener listener) {
        listeners.add(listener);
    }

    public void removeListener(SimulationListener listener) {
        listeners.remove(listener);
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    public void setStrategy(SignalStrategy strategy) {
        controller.setStrategy(strategy);
    }

    public SignalController getController() {
        return controller;
    }

    public Lane getLane(Direction d) {
        return lanes.get(d);
    }

    public List<Lane> getLanes() {
        return Collections.unmodifiableList(new ArrayList<Lane>(lanes.values()));
    }

    public Statistics getStatistics() {
        return statistics;
    }

    public SimulationConfig getConfig() {
        return config;
    }

    public double getTime() {
        return time;
    }

    public int getVehiclesInSystem() {
        int total = 0;
        for (Lane lane : lanes.values()) {
            total += lane.getVehicleCount();
        }
        return total;
    }

    /** @return a summary of the run so far, ready for the history file */
    public RunRecord createRecord() {
        return new RunRecord(config.getName(), controller.getStrategy().getName(),
                statistics, controller.getSwitchCount());
    }
}
