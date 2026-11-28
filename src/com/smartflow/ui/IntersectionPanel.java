package com.smartflow.ui;

import com.smartflow.engine.SimulationEngine;
import com.smartflow.model.Direction;
import com.smartflow.model.Lane;
import com.smartflow.model.LightState;
import com.smartflow.model.Vehicle;
import com.smartflow.signal.SignalController;
import com.smartflow.signal.SignalStage;

import javax.swing.JPanel;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.util.Locale;

/**
 * Custom-painted, top-down view of the junction. Everything is drawn in a
 * 700 x 700 "world" and scaled to the panel size, so the view works on any
 * screen resolution.
 */
public class IntersectionPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int WORLD = 700;
    private static final int C = WORLD / 2;      // centre of the junction
    private static final int R = 60;             // half road width
    private static final int S = (int) Lane.STOP_OFFSET;

    private static final Color GRASS = new Color(0x7CB342);
    private static final Color SIDEWALK = new Color(0xCFD2D6);
    private static final Color ASPHALT = new Color(0x3C4148);
    private static final Color MARKING = new Color(0xF5F5F5);
    private static final Color CENTRE_LINE = new Color(0xFFCA28);

    private final transient SimulationEngine engine;
    private long frame;
    private boolean showSensors = true;
    private double bannerUntil = -1;
    private String bannerText = "";

    public IntersectionPanel(SimulationEngine engine) {
        this.engine = engine;
        setPreferredSize(new Dimension(720, 720));
        setBackground(new Color(0x263238));
        setDoubleBuffered(true);
    }

    /** Called by the animation timer once per frame. */
    public void nextFrame() {
        frame++;
        repaint();
    }

    public void setShowSensors(boolean show) {
        this.showSensors = show;
        repaint();
    }

    /** Shows a red banner for a few simulated seconds (emergency pre-emption). */
    public void showBanner(String text, double durationSeconds) {
        bannerText = text;
        bannerUntil = engine.getTime() + durationSeconds;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        double scale = Math.min(getWidth(), getHeight()) / (double) WORLD;
        g.translate((getWidth() - WORLD * scale) / 2.0, (getHeight() - WORLD * scale) / 2.0);
        g.scale(scale, scale);
        g.clipRect(0, 0, WORLD, WORLD);

        drawCity(g);
        drawRoads(g);
        if (showSensors) {
            drawSensors(g);
        }
        drawVehicles(g);
        drawTrafficLights(g);
        drawQueueBadges(g);
        drawHud(g);
        drawLegend(g);
        drawBanner(g);
        g.dispose();
    }

    // ------------------------------------------------------------------
    // Scenery
    // ------------------------------------------------------------------

    private void drawCity(Graphics2D g) {
        g.setColor(SIDEWALK);
        g.fillRect(0, 0, WORLD, WORLD);
        int edge = C - R - 12;           // size of one corner block
        int far = C + R + 12;
        // NW: office buildings
        g.setColor(new Color(0x9E9E9E));
        g.fillRect(0, 0, edge, edge);
        building(g, 20, 110, 110, 70, new Color(0x78909C));
        building(g, 150, 110, 100, 120, new Color(0x5C6BC0));
        building(g, 20, 200, 110, 60, new Color(0x8D6E63));
        // NE: park with trees and a pond
        g.setColor(GRASS);
        g.fillRect(far, 0, WORLD - far, edge);
        g.setColor(new Color(0x4FC3F7));
        g.fillOval(far + 120, 150, 130, 80);
        int[][] trees = {{far + 30, 30}, {far + 80, 70}, {far + 150, 40}, {far + 230, 90},
            {far + 40, 140}, {far + 60, 220}, {far + 220, 30}, {far + 100, 250}};
        for (int[] t : trees) {
            tree(g, t[0], t[1]);
        }
        // SW: residential blocks
        g.setColor(new Color(0xA1887F));
        g.fillRect(0, far, edge, WORLD - far);
        building(g, 20, far + 20, 90, 90, new Color(0xBCAAA4));
        building(g, 130, far + 20, 130, 60, new Color(0xD7CCC8));
        building(g, 130, far + 100, 130, 80, new Color(0xBCAAA4));
        // SE: hospital (where the ambulances are heading)
        g.setColor(GRASS);
        g.fillRect(far, far, WORLD - far, WORLD - far);
        building(g, far + 25, far + 20, 200, 150, new Color(0xECEFF1));
        g.setColor(new Color(0xC62828));
        g.fillRect(far + 113, far + 55, 24, 80);
        g.fillRect(far + 85, far + 83, 80, 24);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        g.setColor(new Color(0x37474F));
        g.drawString("CITY HOSPITAL", far + 75, far + 190);
        tree(g, far + 250, far + 40);
        tree(g, far + 250, far + 130);
    }

    private static void building(Graphics2D g, int x, int y, int w, int h, Color roof) {
        g.setColor(new Color(0, 0, 0, 70));
        g.fillRect(x + 6, y + 6, w, h);
        g.setColor(roof);
        g.fillRect(x, y, w, h);
        g.setColor(roof.darker());
        g.drawRect(x, y, w, h);
        g.setColor(new Color(255, 255, 255, 40));
        g.fillRect(x + 8, y + 8, w / 3, h / 4);
    }

    private static void tree(Graphics2D g, int x, int y) {
        g.setColor(new Color(0, 0, 0, 50));
        g.fillOval(x - 14, y - 10, 32, 32);
        g.setColor(new Color(0x2E7D32));
        g.fillOval(x - 16, y - 16, 32, 32);
        g.setColor(new Color(0x43A047));
        g.fillOval(x - 10, y - 12, 18, 18);
    }

    private void drawRoads(Graphics2D g) {
        g.setColor(ASPHALT);
        g.fillRect(C - R, 0, 2 * R, WORLD);
        g.fillRect(0, C - R, WORLD, 2 * R);

        // solid white edge lines
        g.setColor(MARKING);
        g.setStroke(new BasicStroke(2f));
        g.drawLine(C - R + 3, 0, C - R + 3, C - R);
        g.drawLine(C + R - 3, 0, C + R - 3, C - R);
        g.drawLine(C - R + 3, C + R, C - R + 3, WORLD);
        g.drawLine(C + R - 3, C + R, C + R - 3, WORLD);
        g.drawLine(0, C - R + 3, C - R, C - R + 3);
        g.drawLine(0, C + R - 3, C - R, C + R - 3);
        g.drawLine(C + R, C - R + 3, WORLD, C - R + 3);
        g.drawLine(C + R, C + R - 3, WORLD, C + R - 3);

        // double yellow centre lines up to the stop lines
        g.setColor(CENTRE_LINE);
        g.setStroke(new BasicStroke(2f));
        for (int off = -2; off <= 2; off += 4) {
            g.drawLine(C + off, 0, C + off, C - S);
            g.drawLine(C + off, C + S, C + off, WORLD);
            g.drawLine(0, C + off, C - S, C + off);
            g.drawLine(C + S, C + off, WORLD, C + off);
        }

        // zebra crossings between stop line and junction box
        g.setColor(new Color(0xEEEEEE));
        int zw = S - R - 6;
        for (int i = C - R + 6; i < C + R - 6; i += 12) {
            g.fillRect(i, C - S + 4, 7, zw);
            g.fillRect(i, C + R + 2, 7, zw);
            g.fillRect(C - S + 4, i, zw, 7);
            g.fillRect(C + R + 2, i, zw, 7);
        }

        // stop lines (only across the incoming half of each road)
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(4f));
        g.drawLine(C - R + 4, C - S, C - 4, C - S);       // from north
        g.drawLine(C + 4, C + S, C + R - 4, C + S);       // from south
        g.drawLine(C + S, C - R + 4, C + S, C - 4);       // from east
        g.drawLine(C - S, C + 4, C - S, C + R - 4);       // from west
        g.setStroke(new BasicStroke(1f));
    }

    private void drawSensors(Graphics2D g) {
        int d = (int) Lane.DETECTION_ZONE;
        g.setColor(new Color(0, 229, 255, 38));
        g.fillRect(C - R + 6, C - S - d, R - 10, d);
        g.fillRect(C + 4, C + S, R - 10, d);
        g.fillRect(C + S, C - R + 6, d, R - 10);
        g.fillRect(C - S - d, C + 4, d, R - 10);
        Stroke dashed = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                new float[] {5f, 5f}, 0f);
        g.setStroke(dashed);
        g.setColor(new Color(0, 229, 255, 150));
        g.drawRect(C - R + 6, C - S - d, R - 10, d);
        g.drawRect(C + 4, C + S, R - 10, d);
        g.drawRect(C + S, C - R + 6, d, R - 10);
        g.drawRect(C - S - d, C + 4, d, R - 10);
        g.setStroke(new BasicStroke(1f));
    }

    // ------------------------------------------------------------------
    // Dynamic content
    // ------------------------------------------------------------------

    private void drawVehicles(Graphics2D g) {
        for (Direction d : Direction.values()) {
            for (Vehicle v : engine.getLane(d).getVehicles()) {
                AffineTransform saved = g.getTransform();
                double s = v.getPosition();
                switch (d) {
                    case NORTH:
                        g.translate(C - 30, C - S - s);
                        g.rotate(Math.PI / 2);
                        break;
                    case SOUTH:
                        g.translate(C + 30, C + S + s);
                        g.rotate(-Math.PI / 2);
                        break;
                    case EAST:
                        g.translate(C + S + s, C - 30);
                        g.rotate(Math.PI);
                        break;
                    default: // WEST
                        g.translate(C - S - s, C + 30);
                        break;
                }
                v.draw(g, frame);            // polymorphic call: Car, Bus, Truck or Ambulance
                g.setTransform(saved);
            }
        }
    }

    private void drawTrafficLights(Graphics2D g) {
        SignalController ctrl = engine.getController();
        drawLight(g, C - R - 30, C - S - 54, ctrl.getLight(Direction.NORTH), "N");
        drawLight(g, C + R + 12, C + S + 8, ctrl.getLight(Direction.SOUTH), "S");
        drawLight(g, C + S + 8, C - R - 58, ctrl.getLight(Direction.EAST), "E");
        drawLight(g, C - S - 26, C + R + 12, ctrl.getLight(Direction.WEST), "W");
    }

    private static void drawLight(Graphics2D g, int x, int y, LightState state, String label) {
        g.setColor(new Color(0, 0, 0, 80));
        g.fillRoundRect(x + 3, y + 3, 20, 48, 8, 8);
        g.setColor(new Color(0x212121));
        g.fillRoundRect(x, y, 20, 48, 8, 8);
        lamp(g, x + 10, y + 9, new Color(0xFF1744), state == LightState.RED);
        lamp(g, x + 10, y + 24, new Color(0xFFC400), state == LightState.YELLOW);
        lamp(g, x + 10, y + 39, new Color(0x00E676), state == LightState.GREEN);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        g.setColor(Color.WHITE);
        g.fillRoundRect(x + 2, y - 14, 16, 13, 4, 4);
        g.setColor(new Color(0x212121));
        g.drawString(label, x + 6, y - 4);
    }

    private static void lamp(Graphics2D g, int cx, int cy, Color color, boolean on) {
        if (on) {
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 90));
            g.fillOval(cx - 11, cy - 11, 22, 22);
            g.setColor(color);
        } else {
            g.setColor(color.darker().darker().darker());
        }
        g.fillOval(cx - 6, cy - 6, 12, 12);
    }

    private void drawQueueBadges(Graphics2D g) {
        badge(g, C + R + 18, 12, Direction.NORTH, false);
        badge(g, WORLD - 8, C + R + 18, Direction.EAST, true);
        badge(g, C + R + 18, WORLD - 40, Direction.SOUTH, false);
        badge(g, 8, C - R - 40, Direction.WEST, false);
    }

    /** @param alignRight if true, x is the right edge of the badge instead of the left */
    private void badge(Graphics2D g, int x, int y, Direction d, boolean alignRight) {
        Lane lane = engine.getLane(d);
        int waiting = lane.getWaitingCount();
        String text = "From " + d.getLabel() + ": " + waiting + " waiting";
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + 14;
        if (alignRight) {
            x -= w;
        }
        Color bg = waiting >= 12 ? new Color(198, 40, 40, 225)
                : waiting >= 6 ? new Color(239, 108, 0, 225) : new Color(38, 50, 56, 210);
        g.setColor(bg);
        g.fillRoundRect(x, y, w, 26, 12, 12);
        g.setColor(Color.WHITE);
        g.drawString(text, x + 7, y + 17);
        if (lane.getBacklogSize() > 0) {
            String more = "+" + lane.getBacklogSize() + " off-screen";
            g.setFont(UiTheme.SMALL);
            g.setColor(new Color(38, 50, 56, 200));
            g.fillRoundRect(x, y + 28, g.getFontMetrics().stringWidth(more) + 12, 18, 10, 10);
            g.setColor(Color.WHITE);
            g.drawString(more, x + 6, y + 41);
        }
    }

    private void drawHud(Graphics2D g) {
        SignalController ctrl = engine.getController();
        g.setComposite(AlphaComposite.SrcOver.derive(0.88f));
        g.setColor(new Color(0x263238));
        g.fillRoundRect(10, 10, 270, 84, 14, 14);
        g.setComposite(AlphaComposite.SrcOver);

        int secs = (int) engine.getTime();
        g.setColor(new Color(0x80CBC4));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        g.drawString("SIMULATED TIME", 22, 30);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        g.drawString(String.format(Locale.US, "%02d:%02d", secs / 60, secs % 60), 22, 52);

        String stage = ctrl.getStage() == SignalStage.ALL_RED ? "ALL RED"
                : ctrl.getGreenAxis().getLabel() + " " + ctrl.getStage().toString().toUpperCase(Locale.US);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        g.setColor(ctrl.getStage() == SignalStage.GREEN ? new Color(0x69F0AE)
                : ctrl.getStage() == SignalStage.YELLOW ? new Color(0xFFD740) : new Color(0xFF8A80));
        g.drawString(stage, 132, 30);
        g.setColor(new Color(0xB0BEC5));
        g.setFont(UiTheme.SMALL);
        g.drawString(String.format(Locale.US, "for %.1f s", ctrl.getTimeInStage()), 132, 48);
        g.drawString(ctrl.getStrategy().getName(), 22, 78);
    }

    private void drawLegend(Graphics2D g) {
        int x = 10;
        int y = WORLD - 92;
        g.setColor(new Color(38, 50, 56, 215));
        g.fillRoundRect(x, y, 168, 82, 12, 12);
        g.setFont(UiTheme.SMALL);
        String[] names = {"Car", "Bus", "Truck", "Ambulance"};
        Color[] colors = {new Color(0x1E88E5), new Color(0xF9A825), new Color(0x1565C0), Color.WHITE};
        for (int i = 0; i < names.length; i++) {
            int yy = y + 16 + i * 17;
            g.setColor(colors[i]);
            g.fillRoundRect(x + 10, yy - 9, 26, 11, 4, 4);
            if (i == 3) {
                g.setColor(new Color(0xD32F2F));
                g.fillRect(x + 20, yy - 8, 4, 9);
            }
            g.setColor(Color.WHITE);
            g.drawString(names[i], x + 44, yy);
        }
        if (showSensors) {
            g.setColor(new Color(0, 229, 255, 160));
            g.fillRect(x + 100, y + 8, 12, 10);
            g.setColor(Color.WHITE);
            g.drawString("Sensor", x + 116, y + 17);
        }
    }

    private void drawBanner(Graphics2D g) {
        if (engine.getTime() > bannerUntil) {
            return;
        }
        boolean blink = (frame / 10) % 2 == 0;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(bannerText) + 40;
        int x = (WORLD - w) / 2;
        int y = 108;
        g.setPaint(new GradientPaint(x, y, new Color(0xB71C1C), x, y + 34,
                blink ? new Color(0xE53935) : new Color(0xC62828)));
        g.fillRoundRect(x, y, w, 34, 16, 16);
        g.setColor(Color.WHITE);
        g.drawString(bannerText, x + 20, y + 22);
    }
}
