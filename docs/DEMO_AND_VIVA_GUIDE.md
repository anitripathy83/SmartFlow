# SmartFlow: Demo Script and Viva Preparation

## 7-minute demo script

1. **Start (30 s).** Run `java -jar SmartFlow.jar`. Introduce the problem in one sentence: "Fixed-timer traffic lights waste time and hold up ambulances. We built a simulator that shows how a smart controller does better."
2. **Show the fixed timer (1 min).** Choose *Morning rush*, set the strategy to *Fixed Timer*, press **F5**. Point out the North-South queue badges turning orange/red while the empty East-West road still gets its full 20 s green.
3. **Switch to adaptive live (1 min).** Change the strategy to *Adaptive* while it runs. Point at the event log ("Strategy changed...") and the falling average delay. Explain gap-out, max-out and pressure in one sentence each.
4. **Ambulance (1 min).** Pick a direction that currently has a red light and press **Dispatch ambulance**. The red banner appears and the light changes. Mention the Decorator pattern.
5. **Benchmark (1.5 min).** Press **Compare all strategies**. Read out the headline (about 47% less waiting, ambulances about 60% faster). Explain that all four ran on the same random seed in parallel threads. Click **Save results to history**, then open **History**.
6. **Error handling (1 min).** *File > Open scenario* > `broken-example.sflow`: the dialog shows line 4. Then *Simulation > Settings*, type `abc` into a field, press Apply: a friendly warning appears.
7. **Code tour (1 min).** Show `Vehicle` -> `Ambulance`, the `SignalStrategy` interface and `EmergencyPreemptionStrategy`.

Before the demo, delete the `data/`, `logs/` and `exports/` folders if you want a clean history, and set the screen resolution to at least 1366 x 768.

## Likely viva questions

| Question | Short answer |
|---|---|
| Where did you use inheritance? | `Vehicle` is abstract; `Car`, `Bus`, `Truck`, `Ambulance` extend it. `FixedTimeStrategy` and `AdaptiveStrategy` extend `AbstractSignalStrategy`. Our exceptions extend `SmartFlowException`. |
| Abstract class vs. interface here? | `Vehicle` has shared *state* (position, speed) and code, so it is an abstract class. `SignalStrategy` is only a *contract* that unrelated classes (including the decorator) implement, so it is an interface. |
| Show polymorphism. | `IntersectionPanel` calls `v.draw(g, frame)` on a `Vehicle` reference; Java runs the subclass version at run time (dynamic binding). The same goes for `strategy.decide(...)`. |
| What is the Decorator here? | `EmergencyPreemptionStrategy` implements `SignalStrategy` and holds another `SignalStrategy`. It adds ambulance rules and otherwise forwards the call, so it works with both fixed and adaptive control. |
| Checked vs. unchecked exceptions? | Our `SmartFlowException` family is checked (extends `Exception`), so callers must handle them. `IllegalArgumentException` (unchecked) is used for programming errors such as a null strategy. |
| Why try-with-resources? | It closes readers and writers automatically even if an exception occurs, which prevents file-handle leaks. |
| Which file formats do you use? | `.sflow` text (BufferedReader/Writer), `.dat` serialized objects (ObjectInput/OutputStream), `.csv` (PrintWriter), `.log` (FileWriter in append mode). |
| How is the benchmark fair? | Every engine uses the same seed and draws the same number of random numbers each step, so all strategies see identical arrivals. |
| Why threads? | `BenchmarkRunner` runs four engines at once on an `ExecutorService`; `SwingWorker` keeps the GUI responsive; the Swing `Timer` updates the animation on the Event Dispatch Thread. |
| How is delay measured? | Actual travel time minus the travel time on an empty road (the standard traffic-engineering definition). |
| What is MVC in your project? | The engine/model/signal packages are the Model and know nothing about Swing; `ui` holds the View/Controller. The same engine runs the GUI, the benchmark and the self-test. |
| How would you add a new strategy? | Write one class that extends `AbstractSignalStrategy`, add it to `StrategyType` and `StrategyFactory`. Nothing else changes (open/closed principle). |
| What is an enum with fields? | `Scenario` stores a label and four arrival rates and has methods like `toConfig()`. |
| What are generics used for? | `CsvExporter.export(List<T extends Exportable>, File)` exports any exportable type; collections like `EnumMap<Direction, Lane>`. |
