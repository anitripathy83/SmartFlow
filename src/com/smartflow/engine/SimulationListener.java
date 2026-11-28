package com.smartflow.engine;

import com.smartflow.model.Axis;
import com.smartflow.model.Direction;
import com.smartflow.model.Vehicle;
import com.smartflow.signal.SignalStage;

/**
 * Observer interface: objects that want to be told about simulation events
 * (the GUI event log, the log-file writer) implement it and register with
 * {@link SimulationEngine#addListener}. All methods have empty default
 * implementations so a listener only overrides what it needs.
 */
public interface SimulationListener {

    default void onStageChanged(double time, Axis greenAxis, SignalStage stage) {
    }

    default void onEmergencyPreemption(double time, Direction direction) {
    }

    default void onVehicleSpawned(double time, Vehicle vehicle) {
    }

    default void onVehicleExited(double time, Vehicle vehicle, double delay) {
    }

    default void onReset() {
    }
}
