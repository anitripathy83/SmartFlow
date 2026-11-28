package com.smartflow.model;

import java.awt.Color;
import java.awt.Graphics2D;

/** A heavy goods truck: slow acceleration and low top speed. */
public class Truck extends Vehicle {

    public Truck(Direction direction, double spawnTime) {
        super(direction, spawnTime);
    }

    @Override
    public String getTypeName() {
        return "Truck";
    }

    @Override
    public double getLength() {
        return 54;
    }

    @Override
    public double getWidth() {
        return 26;
    }

    @Override
    public double getMaxSpeed() {
        return 60;
    }

    @Override
    public double getAcceleration() {
        return 70.0;
    }

    @Override
    public Color getBodyColor() {
        return new Color(0xCFD8DC);
    }

    @Override
    public void draw(Graphics2D g, long frame) {
        // Truck overrides the whole drawing: separate cab and cargo container
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRect(-52, -10, 54, 26);
        // cargo box
        g.setColor(getBodyColor());
        g.fillRect(-54, -13, 38, 26);
        g.setColor(new Color(0x90A4AE));
        g.drawRect(-54, -13, 38, 26);
        for (int x = -50; x < -18; x += 6) {
            g.drawLine(x, -12, x, 12);
        }
        drawDetails(g, frame);
    }

    @Override
    protected void drawDetails(Graphics2D g, long frame) {
        // cab
        g.setColor(new Color(0x1565C0));
        g.fillRoundRect(-15, -11, 15, 22, 5, 5);
        g.setColor(new Color(40, 60, 80, 220));
        g.fillRect(-6, -9, 4, 18);
        drawHeadlights(g);
    }
}
