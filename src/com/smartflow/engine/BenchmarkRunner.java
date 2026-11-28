package com.smartflow.engine;

import com.smartflow.signal.SignalStrategy;
import com.smartflow.signal.StrategyType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runs several strategies on the <i>same</i> traffic in parallel threads and
 * returns their results, best first.
 * <p>
 * Each strategy runs in its own {@link SimulationEngine} on a worker thread
 * of an {@link ExecutorService}; results come back through {@link Future}s.
 */
public class BenchmarkRunner {

    /** Callback for progress reporting (functional interface, usable with lambdas). */
    public interface ProgressListener {
        void onProgress(int percent);
    }

    /** @return the standard set of four strategies used in the comparison */
    public static List<SignalStrategy> defaultStrategies(SimulationConfig config) {
        List<SignalStrategy> list = new ArrayList<SignalStrategy>();
        list.add(StrategyFactory.create(StrategyType.FIXED_TIME, config, false));
        list.add(StrategyFactory.create(StrategyType.FIXED_TIME, config, true));
        list.add(StrategyFactory.create(StrategyType.ADAPTIVE, config, false));
        list.add(StrategyFactory.create(StrategyType.ADAPTIVE, config, true));
        return list;
    }

    /**
     * @param config     traffic to simulate (copied for every thread)
     * @param strategies algorithms to compare
     * @param listener   optional progress callback (may be null)
     * @return one record per strategy, sorted by average delay (best first)
     */
    public List<RunRecord> run(final SimulationConfig config, List<SignalStrategy> strategies,
                               final ProgressListener listener)
            throws InterruptedException, ExecutionException {

        final long stepsPerRun = Math.round(config.getBenchmarkMinutes() * 60 / SimulationEngine.STEP);
        final long totalSteps = stepsPerRun * strategies.size();
        final AtomicLong done = new AtomicLong();

        ExecutorService pool = Executors.newFixedThreadPool(
                Math.min(strategies.size(), Runtime.getRuntime().availableProcessors()));
        try {
            List<Future<RunRecord>> futures = new ArrayList<Future<RunRecord>>();
            for (final SignalStrategy strategy : strategies) {
                Callable<RunRecord> task = new Callable<RunRecord>() {
                    @Override
                    public RunRecord call() {
                        SimulationEngine engine = new SimulationEngine(new SimulationConfig(config), strategy);
                        for (long i = 0; i < stepsPerRun; i++) {
                            engine.step();
                            if (i % 2000 == 0 && listener != null) {
                                long d = done.addAndGet(2000);
                                listener.onProgress((int) Math.min(99, d * 100 / totalSteps));
                            }
                        }
                        return engine.createRecord();
                    }
                };
                futures.add(pool.submit(task));
            }
            List<RunRecord> results = new ArrayList<RunRecord>();
            for (Future<RunRecord> f : futures) {
                results.add(f.get());
            }
            Collections.sort(results); // Comparable: lowest average delay first
            if (listener != null) {
                listener.onProgress(100);
            }
            return results;
        } finally {
            pool.shutdown();
        }
    }
}
