package com.smartflow.engine;

import com.smartflow.signal.AdaptiveStrategy;
import com.smartflow.signal.EmergencyPreemptionStrategy;
import com.smartflow.signal.FixedTimeStrategy;
import com.smartflow.signal.SignalStrategy;
import com.smartflow.signal.StrategyType;

/** Creates configured strategy objects (Factory pattern). */
public final class StrategyFactory {

    private StrategyFactory() {
    }

    public static SignalStrategy create(StrategyType type, SimulationConfig config, boolean emergencyPriority) {
        SignalStrategy base;
        switch (type) {
            case FIXED_TIME:
                base = new FixedTimeStrategy(config.getFixedGreenTime());
                break;
            case ADAPTIVE:
                base = new AdaptiveStrategy(config.getMinGreen(), config.getMaxGreen());
                break;
            default:
                throw new IllegalArgumentException("Unsupported strategy: " + type);
        }
        return emergencyPriority ? new EmergencyPreemptionStrategy(base) : base;
    }

    /** Uses the strategy type and emergency flag stored in the configuration. */
    public static SignalStrategy create(SimulationConfig config) {
        return create(config.getStrategyType(), config, config.isEmergencyPriority());
    }
}
