package com.smartflow;

import com.smartflow.engine.BenchmarkRunner;
import com.smartflow.engine.RunRecord;
import com.smartflow.engine.Scenario;
import com.smartflow.engine.SimulationConfig;
import com.smartflow.exception.InvalidConfigurationException;
import com.smartflow.exception.ScenarioFileException;
import com.smartflow.io.ConfigManager;
import com.smartflow.model.Direction;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * Command-line mode, useful for quick experiments and automated checks.
 * <pre>
 *   java -jar SmartFlow.jar --benchmark        compare strategies on every built-in scenario
 *   java -jar SmartFlow.jar --selftest         run built-in sanity checks
 * </pre>
 */
public final class ConsoleApp {

    private ConsoleApp() {
    }

    public static void benchmarkAll() throws Exception {
        BenchmarkRunner runner = new BenchmarkRunner();
        for (Scenario s : Scenario.values()) {
            SimulationConfig config = s.toConfig();
            List<RunRecord> results = runner.run(config, BenchmarkRunner.defaultStrategies(config), null);
            System.out.println();
            System.out.println("Scenario: " + s.getLabel() + "  (" + config.getBenchmarkMinutes() + " simulated minutes)");
            System.out.println(String.format(Locale.US, "  %-38s %8s %8s %9s %8s %7s",
                    "Strategy", "Served", "AvgDly", "AmbDly", "MaxQ", "Thru"));
            for (RunRecord r : results) {
                System.out.println(String.format(Locale.US, "  %-38s %8d %8.1f %9.1f %8d %7.1f",
                        r.getStrategy(), r.getVehiclesServed(), r.getAverageDelay(),
                        r.getAverageAmbulanceDelay(), r.getMaxQueue(), r.getThroughput()));
            }
        }
    }

    /** Tiny self-test without external libraries; returns number of failures. */
    public static int selfTest() {
        int failures = 0;

        // 1. validation rejects bad values
        try {
            new SimulationConfig().setArrivalRate(Direction.NORTH, -5);
            failures += fail("negative arrival rate was accepted");
        } catch (InvalidConfigurationException expected) {
            pass("negative arrival rate rejected: " + expected.getMessage());
        }

        // 2. min/max relationship is checked
        try {
            SimulationConfig c = new SimulationConfig();
            c.setMinGreen(30);
            c.setMaxGreen(20);
            c.validate();
            failures += fail("max green < min green was accepted");
        } catch (InvalidConfigurationException expected) {
            pass("min/max green relationship enforced");
        }

        // 3. save + load round trip
        try {
            File tmp = File.createTempFile("smartflow", ".sflow");
            SimulationConfig original = Scenario.STADIUM_EVENT.toConfig();
            ConfigManager.save(original, tmp);
            SimulationConfig loaded = ConfigManager.load(tmp);
            if (loaded.getArrivalRate(Direction.EAST) == original.getArrivalRate(Direction.EAST)
                    && loaded.getName().equals(original.getName())) {
                pass("scenario file round trip");
            } else {
                failures += fail("scenario file round trip changed values");
            }
            if (!tmp.delete()) {
                tmp.deleteOnExit();
            }
        } catch (Exception e) {
            failures += fail("round trip threw " + e);
        }

        // 4. malformed file gives a line number
        try {
            File bad = File.createTempFile("smartflow-bad", ".sflow");
            java.nio.file.Files.write(bad.toPath(), "name=x\nrate.NORTH=abc\n".getBytes("UTF-8"));
            try {
                ConfigManager.load(bad);
                failures += fail("malformed file was accepted");
            } catch (ScenarioFileException expected) {
                if (expected.getLineNumber() == 2) {
                    pass("malformed file reported at line 2");
                } else {
                    failures += fail("wrong line number " + expected.getLineNumber());
                }
            }
            if (!bad.delete()) {
                bad.deleteOnExit();
            }
        } catch (Exception e) {
            failures += fail("malformed-file test threw " + e);
        }

        // 5. adaptive beats fixed on unbalanced traffic
        try {
            SimulationConfig c = Scenario.MORNING_RUSH.toConfig();
            c.setBenchmarkMinutes(10);
            List<RunRecord> r = new BenchmarkRunner().run(c, BenchmarkRunner.defaultStrategies(c), null);
            if (r.get(0).getStrategy().startsWith("Adaptive")) {
                pass("adaptive strategy has the lowest delay (" + r.get(0).getStrategy() + ")");
            } else {
                failures += fail("best strategy was " + r.get(0).getStrategy());
            }
        } catch (Exception e) {
            failures += fail("benchmark threw " + e);
        }

        System.out.println(failures == 0 ? "\nAll self-tests passed." : "\n" + failures + " self-test(s) FAILED.");
        return failures;
    }

    private static void pass(String msg) {
        System.out.println("  [PASS] " + msg);
    }

    private static int fail(String msg) {
        System.out.println("  [FAIL] " + msg);
        return 1;
    }
}
