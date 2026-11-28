package com.smartflow.signal;

import com.smartflow.model.Axis;

/**
 * Sensor-driven "smart" controller.
 * <p>
 * After the minimum green it ends the current green as soon as one of these
 * rules fires (and only if someone is actually waiting on the red axis):
 * <ol>
 *   <li><b>Gap-out</b> - no vehicle is approaching on the green axis any more.</li>
 *   <li><b>Pressure</b> - the queue on the red axis is clearly larger than the
 *       traffic still using the green.</li>
 *   <li><b>Max-out</b> - the green has reached its maximum length, so the
 *       other axis is never starved.</li>
 * </ol>
 */
public class AdaptiveStrategy extends AbstractSignalStrategy {

    private final double maxGreen;
    private final double pressureFactor;

    public AdaptiveStrategy(double minGreen, double maxGreen) {
        this(minGreen, maxGreen, 2.0);
    }

    public AdaptiveStrategy(double minGreen, double maxGreen, double pressureFactor) {
        super("Adaptive (Smart)", minGreen);
        if (maxGreen <= minGreen) {
            throw new IllegalArgumentException("Maximum green must be larger than minimum green");
        }
        this.maxGreen = maxGreen;
        this.pressureFactor = pressureFactor;
    }

    @Override
    protected Decision evaluate(Axis currentGreen, double timeInGreen, TrafficSnapshot snapshot) {
        Axis red = currentGreen.other();
        int waitingOnRed = snapshot.getWaiting(red);
        int usingGreen = snapshot.getApproaching(currentGreen);

        if (waitingOnRed == 0) {
            return Decision.HOLD;                     // nobody to serve - stay green
        }
        if (usingGreen == 0) {
            return Decision.SWITCH;                   // gap-out
        }
        if (timeInGreen >= maxGreen) {
            return Decision.SWITCH;                   // max-out (fairness)
        }
        if (waitingOnRed >= pressureFactor * usingGreen + 4) {
            return Decision.SWITCH;                   // queue pressure
        }
        return Decision.HOLD;
    }

    @Override
    public String getDescription() {
        return "Green length follows live sensor data (min " + (int) minGreen
                + " s, max " + (int) maxGreen + " s).";
    }
}
