package com.smartflow.ui;

import com.smartflow.engine.Scenario;
import com.smartflow.engine.SimulationConfig;
import com.smartflow.engine.SimulationEngine;
import com.smartflow.engine.SimulationListener;
import com.smartflow.engine.StrategyFactory;
import com.smartflow.exception.DataPersistenceException;
import com.smartflow.exception.InvalidConfigurationException;
import com.smartflow.exception.ScenarioFileException;
import com.smartflow.io.AppPaths;
import com.smartflow.io.ConfigManager;
import com.smartflow.io.EventLogger;
import com.smartflow.io.RunHistoryRepository;
import com.smartflow.model.Axis;
import com.smartflow.model.Direction;
import com.smartflow.model.Vehicle;
import com.smartflow.signal.SignalStage;
import com.smartflow.signal.SignalStrategy;
import com.smartflow.signal.StrategyType;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.BadLocationException;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Main application window (View + Controller in MVC). It owns the
 * {@link SimulationEngine} and drives it with a Swing {@link Timer}.
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int FRAME_MS = 33;           // ~30 frames per second
    private static final int MAX_LOG_LINES = 400;

    private final transient SimulationConfig config;
    private final transient SimulationEngine engine;
    private final transient RunHistoryRepository history = new RunHistoryRepository(AppPaths.HISTORY_FILE);
    private transient EventLogger fileLogger;

    private final IntersectionPanel intersection;
    private final StatsPanel statsPanel = new StatsPanel();
    private final QueueChartPanel queueChart = new QueueChartPanel();
    private final JTextArea eventLog = new JTextArea();

    private final JComboBox<Scenario> scenarioBox = new JComboBox<Scenario>(Scenario.values());
    private final JComboBox<StrategyType> strategyBox = new JComboBox<StrategyType>(StrategyType.values());
    private final JCheckBox emergencyBox = new JCheckBox("Emergency vehicle priority");
    private final JLabel strategyInfo = new JLabel();
    private final Map<Direction, JSlider> rateSliders = new EnumMap<Direction, JSlider>(Direction.class);
    private final Map<Direction, JLabel> rateLabels = new EnumMap<Direction, JLabel>(Direction.class);
    private final JSlider speedSlider = new JSlider(1, 10, 2);
    private final JLabel speedLabel = new JLabel("2x");
    private final JButton startButton = new JButton("Start");
    private final JComboBox<Direction> ambulanceFrom = new JComboBox<Direction>(Direction.values());

    private final Timer timer;
    private long lastFrameNanos;
    private double nextChartSample;
    private boolean updatingWidgets;

    public MainFrame() {
        super("SmartFlow - Adaptive Traffic Signal Simulator");
        installErrorHandler();
        prepareFiles();

        config = Scenario.BALANCED.toConfig();
        engine = new SimulationEngine(config, StrategyFactory.create(config));
        intersection = new IntersectionPanel(engine);
        engine.addListener(new GuiEventListener());
        if (fileLogger != null) {
            engine.addListener(fileLogger);
        }

        setJMenuBar(buildMenu());
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.PANEL_BG);
        root.add(statsPanel, BorderLayout.NORTH);
        root.add(intersection, BorderLayout.CENTER);
        root.add(buildSidebar(), BorderLayout.EAST);
        setContentPane(root);

        timer = new Timer(FRAME_MS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onFrame();
            }
        });
        updateWidgetsFromConfig();
        statsPanel.update(engine);
        log("Welcome to SmartFlow. Press Start (F5) to begin.");

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                shutdown();
            }
        });
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1360, screen.width), Math.min(900, screen.height - 40));
        setMinimumSize(new Dimension(1000, 680));
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------------
    // Start-up helpers
    // ------------------------------------------------------------------

    private void installErrorHandler() {
        Thread.setDefaultUncaughtExceptionHandler((thread, ex) -> {
            ex.printStackTrace();
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(MainFrame.this,
                    "Unexpected error: " + ex, "SmartFlow error", JOptionPane.ERROR_MESSAGE));
        });
    }

    private void prepareFiles() {
        try {
            AppPaths.ensureFolders();
            exportExampleScenarios();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Could not create working folders: " + e.getMessage(),
                    "File problem", JOptionPane.WARNING_MESSAGE);
        }
        try {
            history.load();
        } catch (DataPersistenceException e) {
            JOptionPane.showMessageDialog(null, e.getMessage() + "\nStarting with an empty history.",
                    "History not loaded", JOptionPane.WARNING_MESSAGE);
        }
        try {
            fileLogger = new EventLogger(AppPaths.LOG_DIR);
        } catch (IOException e) {
            fileLogger = null; // keep running without a log file
            System.err.println("Event log disabled: " + e.getMessage());
        }
    }

    /** On the first run, writes every built-in scenario as an example .sflow file. */
    private void exportExampleScenarios() {
        for (Scenario s : Scenario.values()) {
            File f = new File(AppPaths.SCENARIO_DIR, s.name().toLowerCase(Locale.ROOT) + ".sflow");
            if (!f.exists()) {
                try {
                    ConfigManager.save(s.toConfig(), f);
                } catch (ScenarioFileException e) {
                    System.err.println(e.getMessage());
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Layout
    // ------------------------------------------------------------------

    private JMenuBar buildMenu() {
        JMenuBar bar = new JMenuBar();

        JMenu file = new JMenu("File");
        file.add(item("Open scenario...", KeyEvent.VK_O, e -> openScenario()));
        file.add(item("Save scenario...", KeyEvent.VK_S, e -> saveScenario()));
        file.addSeparator();
        file.add(item("Exit", KeyEvent.VK_Q, e -> shutdown()));

        JMenu sim = new JMenu("Simulation");
        JMenuItem startItem = new JMenuItem("Start / Pause");
        startItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
        startItem.addActionListener(e -> toggleRunning());
        sim.add(startItem);
        sim.add(item("Reset", KeyEvent.VK_R, e -> resetSimulation()));
        sim.add(item("Dispatch ambulance", KeyEvent.VK_E, e -> dispatchAmbulance()));
        sim.addSeparator();
        sim.add(item("Settings...", KeyEvent.VK_COMMA, e -> openSettings()));

        JMenu tools = new JMenu("Analysis");
        tools.add(item("Compare strategies (benchmark)...", KeyEvent.VK_B, e -> openBenchmark()));
        tools.add(item("Save current run to history", KeyEvent.VK_K, e -> saveCurrentRun()));
        tools.add(item("Run history...", KeyEvent.VK_H, e -> new HistoryDialog(this, history).setVisible(true)));

        JMenu help = new JMenu("Help");
        help.add(item("How it works", 0, e -> showHowItWorks()));
        help.add(item("About", 0, e -> showAbout()));

        bar.add(file);
        bar.add(sim);
        bar.add(tools);
        bar.add(help);
        return bar;
    }

    private static JMenuItem item(String text, int ctrlKey, ActionListener action) {
        JMenuItem mi = new JMenuItem(text);
        if (ctrlKey != 0) {
            mi.setAccelerator(KeyStroke.getKeyStroke(ctrlKey, InputEvent.CTRL_DOWN_MASK));
        }
        mi.addActionListener(action);
        return mi;
    }

    private JPanel buildSidebar() {
        JPanel controls = new WidthTrackingPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        controls.setBackground(UiTheme.PANEL_BG);

        // --- scenario & strategy
        JPanel strategyPanel = new JPanel(new GridLayout(0, 1, 0, 4));
        UiTheme.section(strategyPanel, "Scenario & signal strategy");
        strategyPanel.add(scenarioBox);
        strategyPanel.add(strategyBox);
        strategyPanel.add(emergencyBox);
        strategyInfo.setFont(UiTheme.SMALL);
        strategyInfo.setForeground(UiTheme.TEXT_MUTED);
        strategyPanel.add(strategyInfo);
        scenarioBox.addActionListener(e -> applyScenario((Scenario) scenarioBox.getSelectedItem()));
        strategyBox.addActionListener(e -> onStrategyChanged());
        emergencyBox.addActionListener(e -> onStrategyChanged());

        // --- traffic demand sliders
        JPanel demand = new JPanel(new GridLayout(0, 1, 0, 0));
        UiTheme.section(demand, "Traffic demand (vehicles per minute)");
        for (final Direction d : Direction.values()) {
            JSlider slider = new JSlider(0, (int) SimulationConfig.MAX_ARRIVAL_RATE, 10);
            JLabel value = new JLabel();
            value.setPreferredSize(new Dimension(100, 18));
            slider.addChangeListener(e -> onRateChanged(d));
            rateSliders.put(d, slider);
            rateLabels.put(d, value);
            JPanel row = new JPanel(new BorderLayout(6, 0));
            row.setOpaque(false);
            row.add(value, BorderLayout.WEST);
            row.add(slider, BorderLayout.CENTER);
            demand.add(row);
        }

        // --- simulation controls
        JPanel simPanel = new JPanel(new GridLayout(0, 1, 0, 5));
        UiTheme.section(simPanel, "Simulation");
        JButton reset = new JButton("Reset");
        startButton.addActionListener(e -> toggleRunning());
        reset.addActionListener(e -> resetSimulation());
        JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
        buttons.setOpaque(false);
        buttons.add(startButton);
        buttons.add(reset);
        simPanel.add(buttons);

        JPanel speedRow = new JPanel(new BorderLayout(6, 0));
        speedRow.setOpaque(false);
        speedRow.add(new JLabel("Speed"), BorderLayout.WEST);
        speedRow.add(speedSlider, BorderLayout.CENTER);
        speedRow.add(speedLabel, BorderLayout.EAST);
        speedSlider.addChangeListener(e -> speedLabel.setText(speedSlider.getValue() + "x"));
        simPanel.add(speedRow);

        JCheckBox sensors = new JCheckBox("Show road sensors", true);
        sensors.setOpaque(false);
        sensors.addActionListener(e -> intersection.setShowSensors(sensors.isSelected()));
        simPanel.add(sensors);

        JPanel ambRow = new JPanel(new BorderLayout(6, 0));
        ambRow.setOpaque(false);
        JButton ambulance = new JButton("Dispatch ambulance");
        ambulance.setForeground(UiTheme.DANGER);
        ambulance.addActionListener(e -> dispatchAmbulance());
        ambRow.add(new JLabel("From"), BorderLayout.WEST);
        ambRow.add(ambulanceFrom, BorderLayout.CENTER);
        ambRow.add(ambulance, BorderLayout.EAST);
        simPanel.add(ambRow);

        // --- analysis
        JPanel analysis = new JPanel(new GridLayout(0, 1, 0, 5));
        UiTheme.section(analysis, "Analysis");
        JButton bench = new JButton("Compare all strategies (benchmark)");
        bench.setFont(bench.getFont().deriveFont(java.awt.Font.BOLD));
        bench.addActionListener(e -> openBenchmark());
        JPanel hist = new JPanel(new GridLayout(1, 2, 6, 0));
        hist.setOpaque(false);
        JButton save = new JButton("Save run");
        JButton showHistory = new JButton("History...");
        save.addActionListener(e -> saveCurrentRun());
        showHistory.addActionListener(e -> new HistoryDialog(this, history).setVisible(true));
        hist.add(save);
        hist.add(showHistory);
        analysis.add(bench);
        analysis.add(hist);

        for (JPanel p : new JPanel[] {strategyPanel, demand, simPanel, analysis}) {
            p.setBackground(UiTheme.PANEL_BG);
            p.setAlignmentX(Component.LEFT_ALIGNMENT);
            controls.add(p);
        }
        controls.add(Box.createVerticalGlue());

        // --- tabs: chart and log
        eventLog.setEditable(false);
        eventLog.setFont(UiTheme.MONO);
        eventLog.setLineWrap(true);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Queue chart", queueChart);
        tabs.addTab("Event log", new JScrollPane(eventLog));
        tabs.setPreferredSize(new Dimension(360, 200));

        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UiTheme.PANEL_BG);
        JScrollPane scroll = new JScrollPane(controls,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        sidebar.add(scroll, BorderLayout.CENTER);
        sidebar.add(tabs, BorderLayout.SOUTH);
        sidebar.setPreferredSize(new Dimension(380, 700));
        sidebar.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 6));
        return sidebar;
    }

    // ------------------------------------------------------------------
    // Animation loop
    // ------------------------------------------------------------------

    private void onFrame() {
        long now = System.nanoTime();
        double realDt = Math.min(0.1, (now - lastFrameNanos) / 1e9);
        lastFrameNanos = now;
        engine.advance(realDt * speedSlider.getValue());
        if (engine.getTime() >= nextChartSample) {
            queueChart.addSample(engine.takeSnapshot().getTotalWaiting());
            nextChartSample = engine.getTime() + 0.5;
        }
        statsPanel.update(engine);
        intersection.nextFrame();
    }

    private void toggleRunning() {
        if (timer.isRunning()) {
            timer.stop();
            startButton.setText("Resume");
            log("Paused.");
        } else {
            lastFrameNanos = System.nanoTime();
            timer.start();
            startButton.setText("Pause");
            log("Running " + engine.getController().getStrategy().getName() + ".");
        }
    }

    private void resetSimulation() {
        engine.reset();
        queueChart.clear();
        nextChartSample = 0;
        statsPanel.update(engine);
        intersection.repaint();
        if (!timer.isRunning()) {
            startButton.setText("Start");
        }
    }

    // ------------------------------------------------------------------
    // Widget events
    // ------------------------------------------------------------------

    private void applyScenario(Scenario scenario) {
        if (updatingWidgets || scenario == null) {
            return;
        }
        SimulationConfig preset = scenario.toConfig();
        for (Direction d : Direction.values()) {
            try {
                config.setArrivalRate(d, preset.getArrivalRate(d));
            } catch (InvalidConfigurationException e) {
                log("Scenario value rejected: " + e.getMessage());
            }
        }
        config.setName(scenario.getLabel());
        updateWidgetsFromConfig();
        log("Scenario: " + scenario.getLabel());
    }

    private void onRateChanged(Direction d) {
        int value = rateSliders.get(d).getValue();
        rateLabels.get(d).setText(String.format(Locale.US, "%-6s %2d", d.getLabel(), value));
        if (updatingWidgets) {
            return;
        }
        try {
            config.setArrivalRate(d, value);
            config.setName("Custom scenario");
        } catch (InvalidConfigurationException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Invalid value", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void onStrategyChanged() {
        if (updatingWidgets) {
            return;
        }
        config.setStrategyType((StrategyType) strategyBox.getSelectedItem());
        config.setEmergencyPriority(emergencyBox.isSelected());
        SignalStrategy strategy = StrategyFactory.create(config);
        engine.setStrategy(strategy);
        strategyInfo.setText(wrap(strategy.getDescription()));
        log("Strategy changed to " + strategy.getName());
    }

    /** Copies the configuration into all widgets without triggering their listeners. */
    private void updateWidgetsFromConfig() {
        updatingWidgets = true;
        try {
            for (Direction d : Direction.values()) {
                rateSliders.get(d).setValue((int) Math.round(config.getArrivalRate(d)));
                rateLabels.get(d).setText(String.format(Locale.US, "%-6s %2d", d.getLabel(),
                        (int) Math.round(config.getArrivalRate(d))));
            }
            strategyBox.setSelectedItem(config.getStrategyType());
            emergencyBox.setSelected(config.isEmergencyPriority());
            strategyInfo.setText(wrap(engine.getController().getStrategy().getDescription()));
        } finally {
            updatingWidgets = false;
        }
    }

    /** Wraps text in HTML with a fixed width so the label breaks lines. */
    private static String wrap(String text) {
        return "<html><body style='width:255px'>" + text + "</body></html>";
    }

    /** Panel that always fits the width of its scroll pane (no horizontal scrolling). */
    private static class WidthTrackingPanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return visible.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private void dispatchAmbulance() {
        Direction d = (Direction) ambulanceFrom.getSelectedItem();
        Vehicle v = engine.spawnAmbulance(d);
        log(clock() + " Ambulance dispatched from " + d.getLabel() + " (#" + v.getId() + ")");
        if (!timer.isRunning()) {
            toggleRunning();
        }
    }

    // ------------------------------------------------------------------
    // Files
    // ------------------------------------------------------------------

    private void openScenario() {
        JFileChooser chooser = new JFileChooser(AppPaths.SCENARIO_DIR);
        chooser.setFileFilter(new FileNameExtensionFilter("SmartFlow scenarios (*.sflow)", ConfigManager.EXTENSION));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            SimulationConfig loaded = ConfigManager.load(file);
            config.copyFrom(loaded);
            engine.setStrategy(StrategyFactory.create(config));
            resetSimulation();
            updateWidgetsFromConfig();
            log("Loaded scenario \"" + config.getName() + "\" from " + file.getName());
        } catch (ScenarioFileException e) {
            JOptionPane.showMessageDialog(this, "Could not open " + file.getName() + ":\n" + e.getMessage(),
                    "Scenario file error", JOptionPane.ERROR_MESSAGE);
            log("Scenario load failed: " + e.getMessage());
        } catch (InvalidConfigurationException e) {
            JOptionPane.showMessageDialog(this, file.getName() + " contains an invalid setting:\n" + e.getMessage(),
                    "Invalid scenario", JOptionPane.ERROR_MESSAGE);
            log("Scenario rejected: " + e.getMessage());
        }
    }

    private void saveScenario() {
        String name = JOptionPane.showInputDialog(this, "Scenario name:", config.getName());
        if (name == null) {
            return;
        }
        config.setName(name);
        JFileChooser chooser = new JFileChooser(AppPaths.SCENARIO_DIR);
        chooser.setSelectedFile(new File(AppPaths.SCENARIO_DIR,
                name.replaceAll("[^A-Za-z0-9_-]+", "_").toLowerCase(Locale.ROOT) + ".sflow"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = ConfigManager.withExtension(chooser.getSelectedFile());
        try {
            ConfigManager.save(config, file);
            log("Scenario saved to " + file.getName());
        } catch (ScenarioFileException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Save failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveCurrentRun() {
        if (engine.getStatistics().getExited() == 0) {
            JOptionPane.showMessageDialog(this, "Run the simulation for a while first - no vehicle has been served yet.",
                    "Nothing to save", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        history.add(engine.createRecord());
        try {
            history.save();
            log("Run saved to history (" + history.size() + " runs).");
        } catch (DataPersistenceException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Save failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ------------------------------------------------------------------
    // Dialogs
    // ------------------------------------------------------------------

    private void openSettings() {
        SettingsDialog dialog = new SettingsDialog(this, config);
        dialog.setVisible(true);   // modal: blocks until closed
        if (dialog.isAccepted()) {
            engine.setStrategy(StrategyFactory.create(config));
            updateWidgetsFromConfig();
            log("Settings updated (new seed applies after Reset).");
        }
    }

    private void openBenchmark() {
        new BenchmarkDialog(this, config, history).setVisible(true);
    }

    private void showHowItWorks() {
        JOptionPane.showMessageDialog(this, "<html><body style='width:420px'>"
                + "<h3>How SmartFlow works</h3>"
                + "<p>Vehicles arrive at random from four directions. Road sensors (blue zones) count "
                + "how many vehicles are waiting and approaching.</p><br>"
                + "<p><b>Fixed Timer</b> gives each direction the same green time, like most junctions today.</p><br>"
                + "<p><b>Adaptive</b> reads the sensors: it ends a green early when the road is empty "
                + "and extends it while traffic keeps flowing, within safe minimum and maximum limits.</p><br>"
                + "<p><b>Emergency priority</b> can be added to either strategy: when an ambulance is "
                + "detected, its direction gets green as soon as it is safe.</p><br>"
                + "<p>Use <b>Compare all strategies</b> to run them on identical traffic and see the difference.</p>"
                + "</body></html>", "How it works", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showAbout() {
        JOptionPane.showMessageDialog(this, "<html><h2>SmartFlow 1.0</h2>"
                + "Adaptive Traffic Signal Simulator<br>Java OOP course project, 2026<br><br>"
                + "Event log: " + (fileLogger == null ? "disabled" : fileLogger.getFile().getName())
                + "<br>Saved runs: " + history.size() + "</html>", "About", JOptionPane.INFORMATION_MESSAGE);
    }

    // ------------------------------------------------------------------
    // Logging
    // ------------------------------------------------------------------

    private String clock() {
        int s = (int) engine.getTime();
        return String.format(Locale.US, "[%02d:%02d]", s / 60, s % 60);
    }

    private void log(String text) {
        eventLog.append(text + "\n");
        int excess = eventLog.getLineCount() - MAX_LOG_LINES;
        if (excess > 0) {
            try {
                eventLog.replaceRange("", 0, eventLog.getLineEndOffset(excess - 1));
            } catch (BadLocationException e) {
                eventLog.setText("");
            }
        }
        eventLog.setCaretPosition(eventLog.getDocument().getLength());
    }

    /** Inner class implementing the observer interface for the on-screen log. */
    private class GuiEventListener implements SimulationListener {
        @Override
        public void onStageChanged(double time, Axis greenAxis, SignalStage stage) {
            if (stage == SignalStage.GREEN) {
                log(clock() + " Green for " + greenAxis.getLabel());
            }
        }

        @Override
        public void onEmergencyPreemption(double time, Direction direction) {
            log(clock() + " EMERGENCY: switching for ambulance from " + direction.getLabel());
            intersection.showBanner("EMERGENCY PRIORITY - clearing the way for an ambulance from "
                    + direction.getLabel(), 7);
        }

        @Override
        public void onVehicleExited(double time, Vehicle vehicle, double delay) {
            if (vehicle.isEmergency()) {
                log(String.format(Locale.US, "%s Ambulance #%d cleared the junction (delay %.1f s)",
                        clock(), vehicle.getId(), delay));
            }
        }

        @Override
        public void onReset() {
            log("Simulation reset.");
        }
    }

    // ------------------------------------------------------------------
    // Shutdown
    // ------------------------------------------------------------------

    private void shutdown() {
        timer.stop();
        try {
            history.save();
        } catch (DataPersistenceException e) {
            System.err.println(e.getMessage());
        }
        if (fileLogger != null) {
            try {
                fileLogger.close();
            } catch (IOException e) {
                System.err.println("Could not close log: " + e.getMessage());
            }
        }
        dispose();
        System.exit(0);
    }

    /** Used by the screenshot tool and tests to reach the engine. */
    public SimulationEngine getEngine() {
        return engine;
    }
}
