package com.smartflow.ui;

import com.smartflow.engine.BenchmarkRunner;
import com.smartflow.engine.RunRecord;
import com.smartflow.engine.SimulationConfig;
import com.smartflow.exception.DataPersistenceException;
import com.smartflow.io.AppPaths;
import com.smartflow.io.CsvExporter;
import com.smartflow.io.RunHistoryRepository;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Compares all strategies on identical traffic. The heavy work runs on a
 * background {@link SwingWorker} (which itself uses a thread pool), so the
 * window stays responsive and shows a progress bar.
 */
public class BenchmarkDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient RunHistoryRepository history;
    private final JProgressBar progress = new JProgressBar(0, 100);
    private final JLabel headline = new JLabel(" ");
    private final BarChartPanel delayChart = new BarChartPanel("Average delay per vehicle", "s");
    private final BarChartPanel ambulanceChart = new BarChartPanel("Average ambulance delay", "s");
    private final HistoryTableModel tableModel = new HistoryTableModel();
    private final JButton saveButton = new JButton("Save results to history");
    private final JButton exportButton = new JButton("Export CSV...");
    private transient List<RunRecord> results = new ArrayList<RunRecord>();

    public BenchmarkDialog(JFrame owner, SimulationConfig config, RunHistoryRepository history) {
        super(owner, "Strategy benchmark - " + config.getName(), false);
        this.history = history;

        JLabel intro = new JLabel("<html><b>Same traffic, four controllers.</b> Each strategy simulates "
                + config.getBenchmarkMinutes() + " minutes of \"" + config.getName()
                + "\" traffic with random seed " + config.getSeed() + ", in parallel threads.</html>");
        intro.setBorder(BorderFactory.createEmptyBorder(10, 12, 4, 12));
        progress.setStringPainted(true);
        headline.setFont(UiTheme.TITLE);
        headline.setForeground(UiTheme.ACCENT);
        headline.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));

        JPanel top = new JPanel(new BorderLayout());
        top.add(intro, BorderLayout.NORTH);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        bar.add(progress);
        top.add(bar, BorderLayout.CENTER);
        top.add(headline, BorderLayout.SOUTH);

        JPanel charts = new JPanel(new GridLayout(1, 2, 10, 0));
        charts.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        charts.add(delayChart);
        charts.add(ambulanceChart);

        JTable table = new JTable(tableModel);
        table.setRowHeight(22);
        table.getColumnModel().getColumn(0).setPreferredWidth(130);
        table.getColumnModel().getColumn(1).setPreferredWidth(170);
        table.getColumnModel().getColumn(2).setPreferredWidth(260);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(900, 130));
        tableScroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(4, 12, 4, 12), tableScroll.getBorder()));

        JPanel center = new JPanel(new BorderLayout());
        center.add(charts, BorderLayout.CENTER);
        center.add(tableScroll, BorderLayout.SOUTH);

        JButton close = new JButton("Close");
        saveButton.setEnabled(false);
        exportButton.setEnabled(false);
        saveButton.addActionListener(e -> saveToHistory());
        exportButton.addActionListener(e -> exportCsv());
        close.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(saveButton);
        buttons.add(exportButton);
        buttons.add(close);

        getContentPane().setBackground(Color.WHITE);
        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(1180, 580);
        setLocationRelativeTo(owner);

        start(new SimulationConfig(config));
    }

    private void start(final SimulationConfig config) {
        SwingWorker<List<RunRecord>, Void> worker = new SwingWorker<List<RunRecord>, Void>() {
            @Override
            protected List<RunRecord> doInBackground() throws Exception {
                return new BenchmarkRunner().run(config, BenchmarkRunner.defaultStrategies(config),
                        percent -> setProgress(percent));   // lambda for the progress callback
            }

            @Override
            protected void done() {
                try {
                    showResults(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    progress.setString("Benchmark failed");
                    JOptionPane.showMessageDialog(BenchmarkDialog.this,
                            "Benchmark failed: " + e.getCause(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.addPropertyChangeListener(evt -> {
            if ("progress".equals(evt.getPropertyName())) {
                progress.setValue((Integer) evt.getNewValue());
            }
        });
        worker.execute();
    }

    private void showResults(List<RunRecord> list) {
        this.results = list;
        progress.setValue(100);
        progress.setString("Finished");
        List<String> labels = new ArrayList<String>();
        List<Double> delays = new ArrayList<Double>();
        List<Double> ambulance = new ArrayList<Double>();
        RunRecord fixed = null;
        RunRecord best = list.get(0);   // list is sorted: lowest delay first
        RunRecord bestAmbulance = list.get(0);
        for (RunRecord r : list) {
            labels.add(r.getStrategy());
            delays.add(r.getAverageDelay());
            ambulance.add(r.getAverageAmbulanceDelay());
            if ("Fixed Timer".equals(r.getStrategy())) {
                fixed = r;
            }
            if (r.getAmbulances() > 0 && r.getAverageAmbulanceDelay() < bestAmbulance.getAverageAmbulanceDelay()) {
                bestAmbulance = r;
            }
        }
        delayChart.setData(labels, delays);
        ambulanceChart.setData(labels, ambulance);
        tableModel.setRecords(list);

        if (fixed != null && fixed.getAverageDelay() > 0) {
            double gain = 100 * (fixed.getAverageDelay() - best.getAverageDelay()) / fixed.getAverageDelay();
            String text = String.format(Locale.US, "Best: %s - %.0f%% less waiting than the fixed timer", best.getStrategy(), gain);
            if (fixed.getAverageAmbulanceDelay() > 0) {
                double amb = 100 * (fixed.getAverageAmbulanceDelay() - bestAmbulance.getAverageAmbulanceDelay())
                        / fixed.getAverageAmbulanceDelay();
                text += String.format(Locale.US, "; ambulances %.0f%% faster", amb);
            }
            headline.setText(text + ".");
        }
        saveButton.setEnabled(true);
        exportButton.setEnabled(true);
    }

    private void saveToHistory() {
        history.addAll(results);
        try {
            history.save();
            saveButton.setEnabled(false);
            saveButton.setText("Saved");
        } catch (DataPersistenceException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Save failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser(AppPaths.EXPORT_DIR);
        chooser.setSelectedFile(new File(AppPaths.EXPORT_DIR, "smartflow-benchmark.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        try {
            CsvExporter.export(results, file);
            JOptionPane.showMessageDialog(this, "Saved to " + file.getAbsolutePath());
        } catch (DataPersistenceException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Export failed", JOptionPane.ERROR_MESSAGE);
        }
    }
}
