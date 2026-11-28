package com.smartflow.ui;

import com.smartflow.engine.SimulationConfig;
import com.smartflow.exception.InvalidConfigurationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Locale;

/**
 * Lets the user type advanced settings. Demonstrates input validation:
 * text that is not a number raises {@link NumberFormatException}, numbers out
 * of range raise {@link InvalidConfigurationException}; both are caught and
 * shown as friendly messages, and nothing is changed until all fields are valid.
 */
public class SettingsDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient SimulationConfig config;
    private final JTextField fixedGreen = new JTextField(8);
    private final JTextField minGreen = new JTextField(8);
    private final JTextField maxGreen = new JTextField(8);
    private final JTextField ambulancePct = new JTextField(8);
    private final JTextField seed = new JTextField(8);
    private final JTextField benchMinutes = new JTextField(8);
    private boolean accepted;

    public SettingsDialog(JFrame owner, SimulationConfig config) {
        super(owner, "Simulation settings", true);
        this.config = config;

        fixedGreen.setText(fmt(config.getFixedGreenTime()));
        minGreen.setText(fmt(config.getMinGreen()));
        maxGreen.setText(fmt(config.getMaxGreen()));
        ambulancePct.setText(fmt(config.getAmbulanceProbability() * 100));
        seed.setText(String.valueOf(config.getSeed()));
        benchMinutes.setText(String.valueOf(config.getBenchmarkMinutes()));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 14, 6, 14));
        int row = 0;
        addRow(form, row++, "Fixed timer green time (s)", fixedGreen, "5 - 120");
        addRow(form, row++, "Adaptive minimum green (s)", minGreen, "3 - 60");
        addRow(form, row++, "Adaptive maximum green (s)", maxGreen, "> minimum, up to 180");
        addRow(form, row++, "Ambulance share of traffic (%)", ambulancePct, "0 - 50");
        addRow(form, row++, "Random seed", seed, "any whole number");
        addRow(form, row, "Benchmark length (minutes)", benchMinutes, "1 - 240");

        JButton ok = new JButton("Apply");
        JButton cancel = new JButton("Cancel");
        ok.addActionListener(e -> apply());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(ok);
        buttons.add(cancel);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(ok);
        pack();
        setLocationRelativeTo(owner);
    }

    private static void addRow(JPanel form, int row, String label, JTextField field, String hint) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        form.add(field, c);
        c.gridx = 2;
        JLabel h = new JLabel(hint);
        h.setFont(UiTheme.SMALL);
        h.setForeground(UiTheme.TEXT_MUTED);
        form.add(h, c);
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.US, "%.2f", v);
    }

    private static double number(JTextField field, String name) {
        try {
            return Double.parseDouble(field.getText().trim());
        } catch (NumberFormatException e) {
            field.requestFocus();
            throw new NumberFormatException("\"" + field.getText() + "\" is not a number (" + name + ")");
        }
    }

    private void apply() {
        try {
            // work on a copy first so a half-valid form changes nothing
            SimulationConfig candidate = new SimulationConfig(config);
            candidate.setFixedGreenTime(number(fixedGreen, "fixed green"));
            candidate.setMinGreen(number(minGreen, "minimum green"));
            candidate.setMaxGreen(number(maxGreen, "maximum green"));
            candidate.setAmbulanceProbability(number(ambulancePct, "ambulance share") / 100.0);
            candidate.setSeed((long) number(seed, "seed"));
            candidate.setBenchmarkMinutes((int) number(benchMinutes, "benchmark length"));
            candidate.validate();
            config.copyFrom(candidate);
            accepted = true;
            dispose();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Please enter a number", JOptionPane.WARNING_MESSAGE);
        } catch (InvalidConfigurationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Value out of range", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** @return true if the user pressed Apply and all values were valid */
    public boolean isAccepted() {
        return accepted;
    }
}
