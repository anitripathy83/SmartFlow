# SmartFlow: Adaptive Traffic Signal Simulator

SmartFlow is a Java Swing desktop application that simulates a four-way city junction and compares the
**fixed-timer traffic lights** used at most junctions today with an **adaptive, sensor-driven controller**
that also gives **ambulances priority**. A built-in benchmark runs every strategy on identical traffic and shows
how much waiting time the smart controller saves (typically 40-50% less delay, and ambulances about 60% faster).

![Main window](docs/screenshot-main.png)

## Features

- Animated top-down junction with cars, buses, trucks and ambulances, live traffic lights and road sensors
- Two control strategies (Fixed Timer and Adaptive), each with optional Emergency Priority
- Five ready-made scenarios (balanced, morning rush, evening rush, late night, stadium event) plus live sliders
- "Dispatch ambulance" button to watch emergency pre-emption happen
- Live dashboard (delay, throughput, queue chart, event log)
- Benchmark that runs four strategies in parallel threads on the same random traffic, with bar charts
- Saves and loads scenarios (`.sflow` text files), keeps a run history (serialized file), exports CSV, writes a daily event log

## Java concepts demonstrated

| Concept | Where |
|---|---|
| Inheritance & abstract classes | `Vehicle` → `Car`, `Bus`, `Truck`, `Ambulance`; `AbstractSignalStrategy` → `FixedTimeStrategy`, `AdaptiveStrategy`; `SmartFlowException` hierarchy |
| Interfaces (incl. default methods) | `SignalStrategy`, `Drawable`, `Exportable`, `SimulationListener` |
| Polymorphism | `vehicle.draw(...)`, `strategy.decide(...)` |
| Encapsulation | private fields with validating setters in `SimulationConfig` |
| Custom & built-in exception handling | `InvalidConfigurationException`, `ScenarioFileException`, `DataPersistenceException`; try-with-resources; `NumberFormatException` |
| File handling | `ConfigManager` (text read/write), `CsvExporter`, `RunHistoryRepository` (object serialization), `EventLogger` (append log) |
| GUI (Swing) | `MainFrame`, custom painting in `IntersectionPanel`, dialogs, `JTable` with custom `TableModel`, menus and shortcuts |
| Collections & generics | `EnumMap`, `ArrayDeque`, `ArrayList`, `<T extends Exportable>` |
| Multithreading | `ExecutorService` + `Callable`/`Future` in `BenchmarkRunner`, `SwingWorker`, Swing `Timer` |
| Enums, lambdas, inner & anonymous classes | `Direction`, `Scenario`, `Decision`; listeners |
| Design patterns | Strategy, Decorator, Template Method, Observer, Factory, MVC |

## Running

You need **Java 8 or newer** (JDK to build, JRE is enough to run the JAR).

```bash
java -jar SmartFlow.jar               # start the application
java -jar SmartFlow.jar --benchmark   # console comparison of all scenarios
java -jar SmartFlow.jar --selftest    # built-in sanity checks
```

To rebuild from source run `build.sh` (macOS/Linux) or `build.bat` (Windows).
In IntelliJ IDEA / Eclipse / NetBeans: open the folder, mark `src` as the source root, run `com.smartflow.Main`.

Keyboard shortcuts: F5 start/pause, Ctrl+R reset, Ctrl+E dispatch ambulance, Ctrl+B benchmark, Ctrl+H history,
Ctrl+O / Ctrl+S open / save scenario.

## Project structure

```
src/com/smartflow/
  Main.java, ConsoleApp.java      entry points
  model/      Vehicle hierarchy, Lane, Direction, Axis, LightState, Drawable
  signal/     SignalStrategy + implementations, SignalController, TrafficSnapshot
  engine/     SimulationEngine, SimulationConfig, Statistics, BenchmarkRunner, RunRecord, Scenario
  io/         ConfigManager, CsvExporter, RunHistoryRepository, EventLogger, AppPaths
  exception/  custom exception hierarchy
  ui/         Swing windows and custom-painted panels
scenarios/    example scenario files (broken-example.sflow shows error handling)
```

At run time the app creates `data/` (run history), `logs/` (event log) and `exports/` (CSV files) in the working folder.
