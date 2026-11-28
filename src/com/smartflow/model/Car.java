package com.smartflow.model;

import java.awt.Color;
import java.awt.Graphics2D;

/** A regular passenger car. Colour is picked from a palette using the vehicle id. */
public class Car extends Vehicle {

    private static final Color[] PALETTE = {
        new Color(0xE53935), new Color(0x1E88E5), new Color(0xFDD835), new Color(0xECEFF1),
        new Color(0x43A047), new Color(0x8E24AA), new Color(0x37474F), new Color(0xFB8C00),
        new Color(0x00ACC1), new Color(0xB0BEC5)
    };

    private final Color color;

    public Car(Direction direction, double spawnTime) {
        super(direction, spawnTime);
        this.color = PALETTE[getId() % PALETTE.length];
    }

    @Override
    public String getTypeName() {
        return "Car";
    }

    @Override
    public double getLength() {
        return 34;
    }

    @Override
    public double getWidth() {
        return 22;
    }

    @Override
    public double getMaxSpeed() {
        return 95;
    }

    @Override
    public Color getBodyColor() {
        return color;
    }

    @Override
    protected void drawDetails(Graphics2D g, long frame) {
        // windscreen and rear window
        g.setColor(new Color(40, 60, 80, 220));
        g.fillRoundRect(-13, -8, 6, 16, 3, 3);
        g.fillRoundRect(-30, -7, 4, 14, 3, 3);
        // roof highlight
        g.setColor(new Color(255, 255, 255, 50));
        g.fillRoundRect(-25, -7, 11, 14, 4, 4);
        drawHeadlights(g);
    }
}
