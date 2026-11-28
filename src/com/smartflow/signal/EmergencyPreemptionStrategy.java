package com.smartflow.signal;

import com.smartflow.model.Axis;

/**
 * Adds emergency-vehicle priority to <i>any</i> other strategy (Decorator pattern).
 * <ul>
 *   <li>If an ambulance is approaching on the green axis, the green is held.</li>
 *   <li>If an ambulance is approaching on the red axis, the green is ended
 *       early (after a short safety minimum) so the ambulance gets through.</li>
 *   <li>Otherwise the wrapped strategy decides as usual.</li>
 * </ul>
 */
public class EmergencyPreemptionStrategy implements SignalStrategy {

    /** Even a pre-empted green lasts at least this long, for safety. */
    public static final double SAFETY_MIN_GREEN = 2.0;

    private final SignalStrategy inner;

    public EmergencyPreemptionStrategy(SignalStrategy inner) {
        if (inner == null) {
            throw new IllegalArgumentException("Wrapped strategy must not be null");
        }
        this.inner = inner;
    }

    @Override
    public Decision decide(Axis currentGreen, double timeInGreen, TrafficSnapshot snapshot) {
        if (snapshot.hasEmergency(currentGreen)) {
            return Decision.HOLD;
        }
        if (snapshot.hasEmergency(currentGreen.other()) && timeInGreen >= SAFETY_MIN_GREEN) {
            return Decision.EMERGENCY_SWITCH;
        }
        return inner.decide(currentGreen, timeInGreen, snapshot);
    }

    @Override
    public String getName() {
        return inner.getName() + " + Emergency Priority";
    }

    @Override
    public String getDescription() {
        return inner.getDescription() + " Ambulances get an immediate green.";
    }

    @Override
    public void reset() {
        inner.reset();
    }

    public SignalStrategy getInner() {
        return inner;
    }

    @Override
    public String toString() {
        return getName();
    }
}
