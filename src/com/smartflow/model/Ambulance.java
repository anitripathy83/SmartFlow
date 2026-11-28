package com.smartflow.model;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Emergency vehicle. It is faster than normal traffic and, when the
 * emergency-priority feature is switched on, the signal controller gives it
 * a green light as soon as it is detected.
 */
public class Ambulance extends Vehicle {

    public Ambulance(Direction direction, double spawnTime) {
        super(direction, spawnTime);
    }

    @Override
    public String getTypeName() {
        return "Ambulance";
    }

    @Override
    public double getLength() {
        return 40;
    }

    @Override
    public double getWidth() {
        return 24;
    }

    @Override
    public double getMaxSpeed() {
        return 120;
    }

    @Override
    public double getAcceleration() {
        return 220.0;
    }

    @Override
    public boolean isEmergency() {
        return true;
    }

    @Override
    public Color getBodyColor() {
        return Color.WHITE;
    }

    @Override
    protected void drawDetails(Graphics2D g, long frame) {
        // red side stripes
        g.setColor(new Color(0xD32F2F));
        g.fillRect(-38, -12, 34, 3);
        g.fillRect(-38, 9, 34, 3);
        // red cross on the roof
        g.fillRect(-26, -2, 12, 4);
        g.fillRect(-22, -6, 4, 12);
        // flashing light bar: alternates red / blue every few frames
        boolean phase = (frame / 6) % 2 == 0;
        g.setColor(phase ? new Color(0xFF1744) : new Color(0x2979FF));
        g.fillRect(-11, -10, 4, 9);
        g.setColor(phase ? new Color(0x2979FF) : new Color(0xFF1744));
        g.fillRect(-11, 1, 4, 9);
        // glow
        g.setColor(phase ? new Color(255, 23, 68, 70) : new Color(41, 121, 255, 70));
        g.fillOval(-26, -22, 30, 44);
        drawHeadlights(g);
    }
}
