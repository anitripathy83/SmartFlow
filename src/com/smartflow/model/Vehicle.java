package com.smartflow.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Abstract base class of every road user in the simulation.
 * <p>
 * Holds the state shared by all vehicles (position, speed, timing) and
 * implements the common movement maths. Subclasses only describe what is
 * different about them: size, top speed, colour, how they look and whether
 * they are an emergency vehicle.
 * <p>
 * Position is measured as the distance (in pixels) from the vehicle's front
 * bumper to the stop line: positive = still approaching, negative = has
 * crossed the stop line.
 */
public abstract class Vehicle implements Drawable {

    /** Thread-safe id generator (benchmarks create vehicles on several threads). */
    private static final AtomicInteger ID_SEQUENCE = new AtomicInteger(1);

    private final int id;
    private final Direction direction;
    private final double spawnTime;

    private double position;
    private double speed;
    private double stoppedTime;

    protected Vehicle(Direction direction, double spawnTime) {
        if (direction == null) {
            throw new IllegalArgumentException("Direction must not be null");
        }
        this.id = ID_SEQUENCE.getAndIncrement();
        this.direction = direction;
        this.spawnTime = spawnTime;
    }

    // ------------------------------------------------------------------
    // Abstract "personality" of a vehicle - implemented by subclasses
    // ------------------------------------------------------------------

    /** @return human readable type, e.g. "Car" */
    public abstract String getTypeName();

    /** @return length in pixels */
    public abstract double getLength();

    /** @return width in pixels */
    public abstract double getWidth();

    /** @return cruising speed in pixels per second */
    public abstract double getMaxSpeed();

    /** @return main body colour */
    public abstract Color getBodyColor();

    // ------------------------------------------------------------------
    // Behaviour that subclasses may override
    // ------------------------------------------------------------------

    /** @return true for vehicles that should receive signal priority */
    public boolean isEmergency() {
        return false;
    }

    /** @return acceleration in pixels per second squared */
    public double getAcceleration() {
        return 150.0;
    }

    /**
     * Time the vehicle would need to travel a distance with no traffic at all.
     * Used to compute delay = actual travel time - free-flow time.
     */
    public double getFreeFlowTime(double distance) {
        return distance / getMaxSpeed();
    }

    // ------------------------------------------------------------------
    // Shared drawing helpers (template for subclasses)
    // ------------------------------------------------------------------

    @Override
    public void draw(Graphics2D g, long frame) {
        double len = getLength();
        double w = getWidth();
        // soft shadow
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRoundRect((int) (-len + 2), (int) (-w / 2 + 3), (int) len, (int) w, 8, 8);
        // body
        g.setColor(getBodyColor());
        g.fillRoundRect((int) -len, (int) (-w / 2), (int) len, (int) w, 8, 8);
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(getBodyColor().darker());
        g.drawRoundRect((int) -len, (int) (-w / 2), (int) len, (int) w, 8, 8);
        drawDetails(g, frame);
    }

    /** Hook for subclass specific details (windows, lights, markings). */
    protected abstract void drawDetails(Graphics2D g, long frame);

    /** Small yellow headlights at the front corners. */
    protected void drawHeadlights(Graphics2D g) {
        double w = getWidth();
        g.setColor(new Color(255, 244, 180));
        g.fillOval(-4, (int) (-w / 2 + 2), 4, 5);
        g.fillOval(-4, (int) (w / 2 - 7), 4, 5);
    }

    // ------------------------------------------------------------------
    // State accessors (encapsulation)
    // ------------------------------------------------------------------

    public int getId() {
        return id;
    }

    public Direction getDirection() {
        return direction;
    }

    public double getSpawnTime() {
        return spawnTime;
    }

    public double getPosition() {
        return position;
    }

    public void setPosition(double position) {
        this.position = position;
    }

    public double getSpeed() {
        return speed;
    }

    public void setSpeed(double speed) {
        this.speed = Math.max(0, speed);
    }

    public double getStoppedTime() {
        return stoppedTime;
    }

    public void addStoppedTime(double dt) {
        this.stoppedTime += dt;
    }

    /** @return true once the front bumper has passed the stop line */
    public boolean hasCrossedStopLine() {
        return position < 0;
    }

    /** @return true if the vehicle is (almost) standing still */
    public boolean isStopped() {
        return speed < 5.0;
    }

    @Override
    public String toString() {
        return getTypeName() + " #" + id + " from " + direction.getLabel();
    }
}
