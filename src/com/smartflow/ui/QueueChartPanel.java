package com.smartflow.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;

/** Live line chart of the total number of waiting vehicles (last two minutes). */
public class QueueChartPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int CAPACITY = 240; // samples (one every 0.5 simulated seconds)

    private final int[] samples = new int[CAPACITY];
    private int count;
    private int head;

    public QueueChartPanel() {
        setPreferredSize(new Dimension(320, 170));
        setBackground(Color.WHITE);
    }

    public void addSample(int value) {
        samples[head] = value;
        head = (head + 1) % CAPACITY;
        count = Math.min(count + 1, CAPACITY);
        repaint();
    }

    public void clear() {
        count = 0;
        head = 0;
        repaint();
    }

    private int sample(int i) {
        int start = (head - count + CAPACITY) % CAPACITY;
        return samples[(start + i) % CAPACITY];
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int left = 34;
        int right = getWidth() - 10;
        int top = 22;
        int bottom = getHeight() - 22;

        int max = 10;
        for (int i = 0; i < count; i++) {
            max = Math.max(max, sample(i));
        }
        max = ((max + 4) / 5) * 5;

        g.setFont(UiTheme.SMALL);
        g.setColor(UiTheme.TEXT_MUTED);
        g.drawString("Vehicles waiting (last 2 simulated minutes)", left, 14);
        for (int k = 0; k <= 4; k++) {
            int y = bottom - (bottom - top) * k / 4;
            g.setColor(new Color(0xECEFF1));
            g.drawLine(left, y, right, y);
            g.setColor(UiTheme.TEXT_MUTED);
            g.drawString(String.valueOf(max * k / 4), 6, y + 4);
        }
        g.drawString("now", right - 20, bottom + 15);
        g.drawString("-2 min", left, bottom + 15);
        if (count < 2) {
            g.dispose();
            return;
        }
        Polygon area = new Polygon();
        area.addPoint(xFor(CAPACITY - count, left, right), bottom);
        int prevX = -1;
        int prevY = -1;
        g.setStroke(new BasicStroke(2f));
        for (int i = 0; i < count; i++) {
            int x = xFor(CAPACITY - count + i, left, right);
            int y = bottom - (bottom - top) * sample(i) / max;
            area.addPoint(x, y);
            if (prevX >= 0) {
                g.setColor(UiTheme.PRIMARY);
                g.drawLine(prevX, prevY, x, y);
            }
            prevX = x;
            prevY = y;
        }
        area.addPoint(prevX, bottom);
        g.setColor(new Color(13, 71, 161, 40));
        g.fillPolygon(area);
        g.dispose();
    }

    private static int xFor(int index, int left, int right) {
        return left + (right - left) * index / (CAPACITY - 1);
    }
}
