package com.smartflow.ui;

import com.smartflow.engine.RunRecord;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Adapts a list of {@link RunRecord}s to a JTable (MVC: table model). */
public class HistoryTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS = {"Time", "Scenario", "Strategy", "Minutes", "Served",
        "Avg delay (s)", "Max delay (s)", "Ambulance delay (s)", "Throughput/min", "Max queue"};

    private final List<RunRecord> rows = new ArrayList<RunRecord>();

    public void setRecords(List<RunRecord> records) {
        rows.clear();
        rows.addAll(records);
        fireTableDataChanged();
    }

    public List<RunRecord> getRecords() {
        return new ArrayList<RunRecord>(rows);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        switch (column) {
            case 0:
            case 1:
            case 2:
                return String.class;
            case 4:
            case 9:
                return Integer.class;
            default:
                return Double.class;
        }
    }

    @Override
    public Object getValueAt(int row, int column) {
        RunRecord r = rows.get(row);
        switch (column) {
            case 0:
                return r.getFormattedTimestamp();
            case 1:
                return r.getScenario();
            case 2:
                return r.getStrategy();
            case 3:
                return round(r.getSimulatedMinutes());
            case 4:
                return r.getVehiclesServed();
            case 5:
                return round(r.getAverageDelay());
            case 6:
                return round(r.getMaxDelay());
            case 7:
                return round(r.getAverageAmbulanceDelay());
            case 8:
                return round(r.getThroughput());
            case 9:
                return r.getMaxQueue();
            default:
                return "";
        }
    }

    private static double round(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
