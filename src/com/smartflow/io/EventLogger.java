package com.smartflow.io;

import com.smartflow.engine.SimulationListener;
import com.smartflow.model.Axis;
import com.smartflow.model.Direction;
import com.smartflow.model.Vehicle;
import com.smartflow.signal.SignalStage;

import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Writes signal changes and emergency events to a daily log file
 * (logs/smartflow-yyyy-MM-dd.log). It is a {@link SimulationListener}, so it
 * receives events automatically once registered with the engine.
 */
public class EventLogger implements SimulationListener, Closeable {

    private final BufferedWriter writer;
    private final File file;

    public EventLogger(File folder) throws IOException {
        String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        this.file = new File(folder, "smartflow-" + day + ".log");
        this.writer = new BufferedWriter(new FileWriter(file, true)); // append mode
        write("=== Session started " + new Date() + " ===");
    }

    private void write(String text) {
        try {
            writer.write(text);
            writer.newLine();
            writer.flush();
        } catch (IOException e) {
            // logging must never stop the simulation - report and continue
            System.err.println("Log write failed: " + e.getMessage());
        }
    }

    private static String clock(double t) {
        int s = (int) t;
        return String.format(Locale.US, "[%02d:%02d]", s / 60, s % 60);
    }

    @Override
    public void onStageChanged(double time, Axis greenAxis, SignalStage stage) {
        if (stage == SignalStage.GREEN) {
            write(clock(time) + " GREEN for " + greenAxis.getLabel());
        }
    }

    @Override
    public void onEmergencyPreemption(double time, Direction direction) {
        write(clock(time) + " EMERGENCY pre-emption for ambulance from " + direction.getLabel());
    }

    @Override
    public void onVehicleExited(double time, Vehicle vehicle, double delay) {
        if (vehicle.isEmergency()) {
            write(String.format(Locale.US, "%s %s cleared the junction, delay %.1f s",
                    clock(time), vehicle, delay));
        }
    }

    @Override
    public void onReset() {
        write("--- simulation reset ---");
    }

    public File getFile() {
        return file;
    }

    @Override
    public void close() throws IOException {
        write("=== Session ended " + new Date() + " ===");
        writer.close();
    }
}
