package com.smartflow.signal;

import com.smartflow.model.Axis;
import com.smartflow.model.Direction;
import com.smartflow.model.LightState;

/**
 * Runs the light sequence GREEN -> YELLOW -> ALL_RED -> (other axis) GREEN.
 * <p>
 * It does not decide <i>when</i> to change - that is delegated to the
 * pluggable {@link SignalStrategy}. Yellow and all-red times are fixed for
 * safety and cannot be shortened by any strategy.
 */
public class SignalController {

    public static final double YELLOW_TIME = 3.0;
    public static final double ALL_RED_TIME = 1.5;

    private SignalStrategy strategy;
    private Axis greenAxis = Axis.NORTH_SOUTH;
    private SignalStage stage = SignalStage.GREEN;
    private double timeInStage;
    private int switchCount;
    private boolean emergencySwitchInProgress;

    public SignalController(SignalStrategy strategy) {
        setStrategy(strategy);
    }

    /**
     * Advances the controller by one time step.
     *
     * @return the strategy's decision for this step (HOLD outside the green stage)
     */
    public Decision tick(double dt, TrafficSnapshot snapshot) {
        timeInStage += dt;
        Decision decision = Decision.HOLD;
        switch (stage) {
            case GREEN:
                decision = strategy.decide(greenAxis, timeInStage, snapshot);
                if (decision != Decision.HOLD) {
                    emergencySwitchInProgress = decision == Decision.EMERGENCY_SWITCH;
                    enter(SignalStage.YELLOW);
                }
                break;
            case YELLOW:
                if (timeInStage >= YELLOW_TIME) {
                    enter(SignalStage.ALL_RED);
                }
                break;
            case ALL_RED:
                if (timeInStage >= ALL_RED_TIME) {
                    greenAxis = greenAxis.other();
                    switchCount++;
                    emergencySwitchInProgress = false;
                    enter(SignalStage.GREEN);
                }
                break;
            default:
                throw new IllegalStateException("Unknown stage " + stage);
        }
        return decision;
    }

    private void enter(SignalStage next) {
        stage = next;
        timeInStage = 0;
    }

    /** @return the colour shown to vehicles arriving from the given direction */
    public LightState getLight(Direction direction) {
        if (direction.getAxis() != greenAxis) {
            return LightState.RED;
        }
        switch (stage) {
            case GREEN:
                return LightState.GREEN;
            case YELLOW:
                return LightState.YELLOW;
            default:
                return LightState.RED;
        }
    }

    public void reset() {
        greenAxis = Axis.NORTH_SOUTH;
        stage = SignalStage.GREEN;
        timeInStage = 0;
        switchCount = 0;
        emergencySwitchInProgress = false;
        strategy.reset();
    }

    public final void setStrategy(SignalStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("Strategy must not be null");
        }
        this.strategy = strategy;
    }

    public SignalStrategy getStrategy() {
        return strategy;
    }

    public Axis getGreenAxis() {
        return greenAxis;
    }

    public SignalStage getStage() {
        return stage;
    }

    public double getTimeInStage() {
        return timeInStage;
    }

    public int getSwitchCount() {
        return switchCount;
    }

    public boolean isEmergencySwitchInProgress() {
        return emergencySwitchInProgress;
    }
}
