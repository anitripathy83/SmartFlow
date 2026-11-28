package com.smartflow.ui;

import com.smartflow.engine.SimulationEngine;
import com.smartflow.engine.Statistics;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.Locale;

/** Row of "KPI cards" showing live performance figures. */
public class StatsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JLabel time = new JLabel();
    private final JLabel served = new JLabel();
    private final JLabel inSystem = new JLabel();
    private final JLabel avgDelay = new JLabel();
    private final JLabel maxDelay = new JLabel();
    private final JLabel throughput = new JLabel();
    private final JLabel ambulance = new JLabel();
    private final JLabel switches = new JLabel();

    public StatsPanel() {
        super(new GridLayout(1, 8, 8, 0));
        setBackground(UiTheme.PANEL_BG);
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(card("Simulated time", time, UiTheme.PRIMARY));
        add(card("Vehicles served", served, UiTheme.PRIMARY));
        add(card("Vehicles in system", inSystem, UiTheme.PRIMARY));
        add(card("Average delay", avgDelay, UiTheme.ACCENT));
        add(card("Worst delay", maxDelay, new Color(0xEF6C00)));
        add(card("Throughput", throughput, UiTheme.PRIMARY));
        add(card("Ambulance delay", ambulance, UiTheme.DANGER));
        add(card("Signal changes", switches, UiTheme.PRIMARY));
    }

    private static JPanel card(String title, JLabel value, Color accent) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(UiTheme.CARD_BG);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accent),
                BorderFactory.createEmptyBorder(6, 10, 6, 8)));
        JLabel t = new JLabel(title.toUpperCase(Locale.US));
        t.setFont(UiTheme.SMALL);
        t.setForeground(UiTheme.TEXT_MUTED);
        value.setFont(UiTheme.VALUE);
        value.setForeground(new Color(0x263238));
        p.add(t, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    /** Refreshes all cards from the engine (called a few times per second). */
    public void update(SimulationEngine engine) {
        Statistics s = engine.getStatistics();
        int secs = (int) engine.getTime();
        time.setText(String.format(Locale.US, "%02d:%02d", secs / 60, secs % 60));
        served.setText(String.valueOf(s.getExited()));
        inSystem.setText(String.valueOf(engine.getVehiclesInSystem()));
        avgDelay.setText(String.format(Locale.US, "%.1f s", s.getAverageDelay()));
        maxDelay.setText(String.format(Locale.US, "%.1f s", s.getMaxDelay()));
        throughput.setText(String.format(Locale.US, "%.1f /min", s.getThroughputPerMinute()));
        ambulance.setText(s.getAmbulancesExited() == 0 ? "-"
                : String.format(Locale.US, "%.1f s", s.getAverageAmbulanceDelay()));
        switches.setText(String.valueOf(engine.getController().getSwitchCount()));
    }
}
