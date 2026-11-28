package com.smartflow.io;

import com.smartflow.engine.SimulationConfig;
import com.smartflow.exception.InvalidConfigurationException;
import com.smartflow.exception.ScenarioFileException;
import com.smartflow.model.Direction;
import com.smartflow.signal.StrategyType;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Saves and loads scenarios as human-readable text files (*.sflow).
 * <pre>
 * # SmartFlow scenario file
 * name=Morning rush
 * rate.NORTH=22.0
 * ...
 * </pre>
 * Every problem is reported as a {@link ScenarioFileException} that names
 * the line at fault, so the user gets a helpful message instead of a crash.
 */
public final class ConfigManager {

    public static final String EXTENSION = "sflow";

    private ConfigManager() {
    }

    /** Writes the configuration to a file (try-with-resources closes the writer). */
    public static void save(SimulationConfig config, File file) throws ScenarioFileException {
        try (BufferedWriter out = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            out.write("# SmartFlow scenario file");
            out.newLine();
            out.write("# saved " + new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date()));
            out.newLine();
            writePair(out, "name", config.getName());
            for (Direction d : Direction.values()) {
                writePair(out, "rate." + d.name(), String.valueOf(config.getArrivalRate(d)));
            }
            writePair(out, "ambulanceProbability", String.valueOf(config.getAmbulanceProbability()));
            writePair(out, "seed", String.valueOf(config.getSeed()));
            writePair(out, "fixedGreen", String.valueOf(config.getFixedGreenTime()));
            writePair(out, "minGreen", String.valueOf(config.getMinGreen()));
            writePair(out, "maxGreen", String.valueOf(config.getMaxGreen()));
            writePair(out, "benchmarkMinutes", String.valueOf(config.getBenchmarkMinutes()));
            writePair(out, "emergencyPriority", String.valueOf(config.isEmergencyPriority()));
            writePair(out, "strategy", config.getStrategyType().name());
        } catch (IOException e) {
            throw new ScenarioFileException("Could not write scenario file " + file.getName(), e);
        }
    }

    private static void writePair(BufferedWriter out, String key, String value) throws IOException {
        out.write(key + "=" + value);
        out.newLine();
    }

    /**
     * Reads a scenario file.
     *
     * @throws ScenarioFileException          if the file is missing, unreadable or malformed
     * @throws InvalidConfigurationException  if the values are readable but not allowed
     */
    public static SimulationConfig load(File file) throws ScenarioFileException, InvalidConfigurationException {
        if (!file.exists()) {
            throw new ScenarioFileException("File not found: " + file.getName(),
                    new FileNotFoundException(file.getAbsolutePath()));
        }
        SimulationConfig config = new SimulationConfig();
        int lineNo = 0;
        try (BufferedReader in = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                lineNo++;
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue; // comments and blank lines
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    throw new ScenarioFileException("expected key=value but found \"" + line + "\"", lineNo);
                }
                String key = line.substring(0, eq).trim();
                String value = line.substring(eq + 1).trim();
                apply(config, key, value, lineNo);
            }
        } catch (IOException e) {
            throw new ScenarioFileException("Could not read scenario file " + file.getName(), e);
        }
        config.validate();
        return config;
    }

    private static void apply(SimulationConfig c, String key, String value, int lineNo)
            throws ScenarioFileException, InvalidConfigurationException {
        try {
            if (key.startsWith("rate.")) {
                Direction d = Direction.valueOf(key.substring(5).toUpperCase(Locale.ROOT));
                c.setArrivalRate(d, Double.parseDouble(value));
                return;
            }
            switch (key) {
                case "name":
                    c.setName(value);
                    break;
                case "ambulanceProbability":
                    c.setAmbulanceProbability(Double.parseDouble(value));
                    break;
                case "seed":
                    c.setSeed(Long.parseLong(value));
                    break;
                case "fixedGreen":
                    c.setFixedGreenTime(Double.parseDouble(value));
                    break;
                case "minGreen":
                    c.setMinGreen(Double.parseDouble(value));
                    break;
                case "maxGreen":
                    c.setMaxGreen(Double.parseDouble(value));
                    break;
                case "benchmarkMinutes":
                    c.setBenchmarkMinutes(Integer.parseInt(value));
                    break;
                case "emergencyPriority":
                    c.setEmergencyPriority(Boolean.parseBoolean(value));
                    break;
                case "strategy":
                    c.setStrategyType(StrategyType.valueOf(value.toUpperCase(Locale.ROOT)));
                    break;
                default:
                    throw new ScenarioFileException("unknown setting \"" + key + "\"", lineNo);
            }
        } catch (NumberFormatException e) {
            throw new ScenarioFileException("\"" + value + "\" is not a valid number for " + key, lineNo, e);
        } catch (IllegalArgumentException e) {
            // thrown by Enum.valueOf for an unknown direction / strategy name
            throw new ScenarioFileException("unknown value \"" + value + "\" for " + key, lineNo, e);
        }
    }

    /** Makes sure a chosen file name ends with .sflow */
    public static File withExtension(File file) {
        if (file.getName().toLowerCase(Locale.ROOT).endsWith("." + EXTENSION)) {
            return file;
        }
        return new File(file.getParentFile(), file.getName() + "." + EXTENSION);
    }
}
