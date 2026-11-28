package com.smartflow.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Simple hand-drawn horizontal bar chart used in the benchmark window. */
public class BarChartPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final String title;
    private final String unit;
    private final List<String> labels = new ArrayList<String>();
    private final List<Double> values = new ArrayList<Double>();

    public BarChartPanel(String title, String unit) {
        this.title = title;
        this.unit = unit;
        setPreferredSize(new Dimension(420, 220));
        setBackground(Color.WHITE);
    }

    public void setData(List<String> newLabels, List<Double> newValues) {
        labels.clear();
        values.clear();
        labels.addAll(newLabels);
        values.addAll(newValues);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(UiTheme.TITLE);
        g.setColor(new Color(0x263238));
        g.drawString(title, 12, 20);
        if (values.isEmpty()) {
            g.setFont(UiTheme.SMALL);
            g.setColor(UiTheme.TEXT_MUTED);
            g.drawString("Running...", 12, 44);
            g.dispose();
            return;
        }
        double max = 0.001;
        for (double v : values) {
            max = Math.max(max, v);
        }
        int labelWidth = Math.min(250, getWidth() / 2);
        int top = 34;
        int barArea = getWidth() - labelWidth - 70;
        int rowHeight = Math.max(26, (getHeight() - top - 10) / values.size());
        Font labelFont = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
        for (int i = 0; i < values.size(); i++) {
            int y = top + i * rowHeight;
            String label = labels.get(i);
            g.setFont(labelFont);
            g.setColor(new Color(0x37474F));
            FontMetrics fm = g.getFontMetrics();
            String shown = label;
            while (fm.stringWidth(shown) > labelWidth - 16 && shown.length() > 4) {
                shown = shown.substring(0, shown.length() - 4) + "...";
            }
            g.drawString(shown, 12, y + rowHeight / 2 + 4);
            int w = (int) (barArea * values.get(i) / max);
            g.setColor(UiTheme.isAdaptive(label) ? UiTheme.ADAPTIVE_COLOR : UiTheme.FIXED_COLOR);
            g.fillRoundRect(labelWidth, y + 4, Math.max(w, 2), rowHeight - 10, 6, 6);
            g.setColor(new Color(0x263238));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            g.drawString(String.format(Locale.US, "%.1f %s", values.get(i), unit),
                    labelWidth + w + 6, y + rowHeight / 2 + 4);
        }
        g.dispose();
    }
}
