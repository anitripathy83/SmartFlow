package com.smartflow.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

/**
 * One incoming lane of the intersection.
 * <p>
 * Vehicles on the visible road are kept in a {@link List} ordered front to
 * back. When the visible road is full, newly arriving vehicles wait in an
 * off-screen {@link Deque} (the "backlog") so no demand is lost.
 */
public class Lane {

    /** Distance from the spawn point to the stop line (px). */
    public static final double LANE_LENGTH = 268;
    /** Distance from the centre of the junction to each stop line (px). */
    public static final double STOP_OFFSET = 82;
    /** Distance from the stop line to the far edge of the junction (px). */
    public static final double CROSSING_LENGTH = 2 * STOP_OFFSET;
    /** Minimum bumper-to-bumper gap (px). */
    public static final double SAFE_GAP = 9;
    /** On yellow, vehicles closer than this to the stop line keep going (px). */
    public static final double YELLOW_GO_ZONE = 18;
    /** Length of the road-side vehicle sensor in front of the stop line (px). */
    public static final double DETECTION_ZONE = 200;

    private final Direction direction;
    private final List<Vehicle> vehicles = new ArrayList<Vehicle>();
    private final Deque<Vehicle> backlog = new ArrayDeque<Vehicle>();

    public Lane(Direction direction) {
        this.direction = direction;
    }

    /** Adds a newly arrived vehicle; it enters the road when there is space. */
    public void enqueue(Vehicle vehicle) {
        backlog.addLast(vehicle);
    }

    /**
     * Moves all vehicles forward by one time step obeying the light and the
     * vehicle in front.
     *
     * @return vehicles that left the visible area during this step
     */
    public List<Vehicle> update(double dt, LightState light) {
        List<Vehicle> exited = new ArrayList<Vehicle>();
        Vehicle leader = null;
        for (Vehicle v : vehicles) {
            double limit = Double.NEGATIVE_INFINITY;

            // 1. obey the signal if the stop line has not been crossed yet
            if (v.getPosition() >= 0 && light != LightState.GREEN) {
                boolean tooCloseToStop = light == LightState.YELLOW
                        && v.getPosition() < YELLOW_GO_ZONE;
                if (!tooCloseToStop) {
                    limit = 0;
                }
            }
            // 2. keep a safe distance from the vehicle in front
            if (leader != null) {
                double leaderTail = leader.getPosition() + leader.getLength() + SAFE_GAP;
                limit = Math.max(limit, leaderTail);
            }

            double targetSpeed = Math.min(v.getMaxSpeed(), v.getSpeed() + v.getAcceleration() * dt);
            double desired = v.getPosition() - targetSpeed * dt;
            double next = Math.min(v.getPosition(), Math.max(desired, limit));
            double moved = v.getPosition() - next;

            v.setSpeed(moved / dt);
            if (!v.hasCrossedStopLine() && moved < 0.25 * v.getMaxSpeed() * dt) {
                v.addStoppedTime(dt);
            }
            v.setPosition(next);
            leader = v;
        }

        // remove vehicles that have fully left the screen
        double exitLine = -(CROSSING_LENGTH + LANE_LENGTH);
        Iterator<Vehicle> it = vehicles.iterator();
        while (it.hasNext()) {
            Vehicle v = it.next();
            if (v.getPosition() + v.getLength() < exitLine) {
                it.remove();
                exited.add(v);
            }
        }

        admitFromBacklog();
        return exited;
    }

    /** Moves waiting vehicles from the backlog onto the road if there is room. */
    private void admitFromBacklog() {
        while (!backlog.isEmpty()) {
            Vehicle next = backlog.peekFirst();
            if (!vehicles.isEmpty()) {
                Vehicle last = vehicles.get(vehicles.size() - 1);
                double lastTail = last.getPosition() + last.getLength();
                if (lastTail + SAFE_GAP > LANE_LENGTH) {
                    return; // no room yet - keep waiting off-screen
                }
            }
            backlog.pollFirst();
            next.setPosition(LANE_LENGTH);
            double entrySpeed = next.getMaxSpeed() * 0.6;
            if (!vehicles.isEmpty()) {
                entrySpeed = Math.min(entrySpeed, vehicles.get(vehicles.size() - 1).getSpeed());
            }
            next.setSpeed(entrySpeed);
            vehicles.add(next);
        }
    }

    /** Total distance a vehicle travels from spawning to leaving the screen. */
    public static double travelDistance(Vehicle v) {
        return LANE_LENGTH + CROSSING_LENGTH + LANE_LENGTH + v.getLength();
    }

    // ------------------------------------------------------------------
    // Sensor read-outs used by the signal strategies
    // ------------------------------------------------------------------

    /** @return vehicles standing still before the stop line plus the backlog */
    public int getWaitingCount() {
        int count = backlog.size();
        for (Vehicle v : vehicles) {
            if (!v.hasCrossedStopLine() && v.isStopped()) {
                count++;
            }
        }
        return count;
    }

    /** @return vehicles inside the detection zone (moving or not) plus the backlog */
    public int getApproachingCount() {
        int count = backlog.size();
        for (Vehicle v : vehicles) {
            if (!v.hasCrossedStopLine() && v.getPosition() <= DETECTION_ZONE) {
                count++;
            }
        }
        return count;
    }

    /** @return true if an emergency vehicle is approaching and has not crossed yet */
    public boolean hasEmergencyApproaching() {
        for (Vehicle v : backlog) {
            if (v.isEmergency()) {
                return true;
            }
        }
        for (Vehicle v : vehicles) {
            if (v.isEmergency() && !v.hasCrossedStopLine()) {
                return true;
            }
        }
        return false;
    }

    public int getBacklogSize() {
        return backlog.size();
    }

    public int getVehicleCount() {
        return vehicles.size() + backlog.size();
    }

    public Direction getDirection() {
        return direction;
    }

    /** @return read-only view of the vehicles on the visible road */
    public List<Vehicle> getVehicles() {
        return Collections.unmodifiableList(vehicles);
    }

    public void clear() {
        vehicles.clear();
        backlog.clear();
    }
}
