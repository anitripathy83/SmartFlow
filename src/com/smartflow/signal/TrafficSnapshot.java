package com.smartflow.signal;

import com.smartflow.model.Axis;
import com.smartflow.model.Direction;

import java.util.EnumMap;
import java.util.Map;

/**
 * Immutable picture of what the road-side sensors see at one moment.
 * Strategies make their decisions only from this object, which keeps them
 * independent from the rest of the simulation (loose coupling).
 */
public final class TrafficSnapshot {

    private final Map<Direction, Integer> waiting;
    private final Map<Direction, Integer> approaching;
    private final Map<Direction, Boolean> emergency;

    public TrafficSnapshot(Map<Direction, Integer> waiting,
                           Map<Direction, Integer> approaching,
                           Map<Direction, Boolean> emergency) {
        this.waiting = new EnumMap<Direction, Integer>(waiting);
        this.approaching = new EnumMap<Direction, Integer>(approaching);
        this.emergency = new EnumMap<Direction, Boolean>(emergency);
    }

    public int getWaiting(Direction d) {
        Integer value = waiting.get(d);
        return value == null ? 0 : value;
    }

    public int getApproaching(Direction d) {
        Integer value = approaching.get(d);
        return value == null ? 0 : value;
    }

    public boolean hasEmergency(Direction d) {
        Boolean value = emergency.get(d);
        return value != null && value;
    }

    /** @return waiting vehicles summed over both directions of an axis */
    public int getWaiting(Axis axis) {
        int sum = 0;
        for (Direction d : Direction.values()) {
            if (d.getAxis() == axis) {
                sum += getWaiting(d);
            }
        }
        return sum;
    }

    /** @return approaching vehicles summed over both directions of an axis */
    public int getApproaching(Axis axis) {
        int sum = 0;
        for (Direction d : Direction.values()) {
            if (d.getAxis() == axis) {
                sum += getApproaching(d);
            }
        }
        return sum;
    }

    /** @return true if any direction of the axis has an emergency vehicle approaching */
    public boolean hasEmergency(Axis axis) {
        for (Direction d : Direction.values()) {
            if (d.getAxis() == axis && hasEmergency(d)) {
                return true;
            }
        }
        return false;
    }

    /** @return total number of waiting vehicles at the whole junction */
    public int getTotalWaiting() {
        return getWaiting(Axis.NORTH_SOUTH) + getWaiting(Axis.EAST_WEST);
    }
}
