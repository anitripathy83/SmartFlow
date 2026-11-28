package com.smartflow.ui;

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
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;

/** Window that lists every saved run, sortable by any column, with CSV export. */
public class HistoryDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient RunHistoryRepository repository;
    private final HistoryTableModel model = new HistoryTableModel();
    private final JLabel summary = new JLabel();

    public HistoryDialog(JFrame owner, RunHistoryRepository repository) {
        super(owner, "Run history", false);
        this.repository = repository;

        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);   // click a header to sort
        table.setRowHeight(22);
        table.getColumnModel().getColumn(0).setPreferredWidth(140);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(260);

        JButton export = new JButton("Export to CSV...");
        JButton clear = new JButton("Clear history");
        JButton close = new JButton("Close");
        export.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                exportCsv();
            }
        });
        clear.addActionListener(e -> clearHistory());
        close.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(export);
        buttons.add(clear);
        buttons.add(close);

        JPanel south = new JPanel(new BorderLayout());
        summary.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        south.add(summary, BorderLayout.WEST);
        south.add(buttons, BorderLayout.EAST);

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        refresh();
        setSize(1180, 420);
        setLocationRelativeTo(owner);
    }

    private void refresh() {
        model.setRecords(repository.getAll());
        summary.setText(repository.size() + " run(s) saved in " + AppPaths.HISTORY_FILE.getName());
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser(AppPaths.EXPORT_DIR);
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files", "csv"));
        chooser.setSelectedFile(new File(AppPaths.EXPORT_DIR, "smartflow-history.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        try {
            CsvExporter.export(model.getRecords(), file);
            JOptionPane.showMessageDialog(this, "Exported " + model.getRowCount() + " rows to\n" + file.getAbsolutePath(),
                    "Export complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (DataPersistenceException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Export failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearHistory() {
        int answer = JOptionPane.showConfirmDialog(this, "Delete all saved runs?", "Clear history",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        repository.clear();
        try {
            repository.save();
        } catch (DataPersistenceException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Save failed", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }
}
