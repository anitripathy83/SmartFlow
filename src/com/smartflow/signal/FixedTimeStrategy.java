package com.smartflow.signal;

import com.smartflow.model.Axis;

/**
 * The traditional controller used at most junctions today: each axis gets
 * the same fixed green time, whether or not anybody is waiting.
 */
public class FixedTimeStrategy extends AbstractSignalStrategy {

    private final double greenTime;

    public FixedTimeStrategy(double greenTime) {
        super("Fixed Timer", Math.min(greenTime, 5.0));
        this.greenTime = greenTime;
    }

    @Override
    protected Decision evaluate(Axis currentGreen, double timeInGreen, TrafficSnapshot snapshot) {
        return timeInGreen >= greenTime ? Decision.SWITCH : Decision.HOLD;
    }

    @Override
    public String getDescription() {
        return "Switches every " + (int) greenTime + " s regardless of traffic.";
    }

    public double getGreenTime() {
        return greenTime;
    }
}
