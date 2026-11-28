package com.smartflow.model;

import java.awt.Color;
import java.awt.Graphics2D;

/** A long, slower public transport bus. */
public class Bus extends Vehicle {

    public Bus(Direction direction, double spawnTime) {
        super(direction, spawnTime);
    }

    @Override
    public String getTypeName() {
        return "Bus";
    }

    @Override
    public double getLength() {
        return 62;
    }

    @Override
    public double getWidth() {
        return 26;
    }

    @Override
    public double getMaxSpeed() {
        return 70;
    }

    @Override
    public double getAcceleration() {
        return 90.0;
    }

    @Override
    public Color getBodyColor() {
        return new Color(0xF9A825);
    }

    @Override
    protected void drawDetails(Graphics2D g, long frame) {
        // roof air-conditioning units
        g.setColor(new Color(0xE0E0E0));
        g.fillRect(-46, -6, 10, 12);
        g.fillRect(-28, -6, 10, 12);
        // side windows
        g.setColor(new Color(40, 60, 80, 200));
        for (int x = -58; x < -6; x += 9) {
            g.fillRect(x, -12, 6, 3);
            g.fillRect(x, 9, 6, 3);
        }
        // front windscreen
        g.fillRect(-6, -10, 4, 20);
        drawHeadlights(g);
    }
}
