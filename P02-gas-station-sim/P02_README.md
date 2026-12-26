# P02 - Gas Station Simulation (Robot Telemetry HUD)

A discrete-event, time-stepped gas station simulation in Java featuring a manual circular queue (`FIFO`) and a blue schematic robot-telemetry HUD built with `Java Swing`.

## Project Structure

* `src/logic/Vehicle.java`: Data model for a vehicle, storing ID, arrival tick, service duration, service start tick, assigned pump ID, and wait-time calculation.
* `src/logic/VehicleQueue.java`: Manual array-backed circular FIFO queue with `head` and `tail` pointers, dynamic capacity growth (`grow()`), and a `snapshot()` copy for safe UI rendering.
* `src/logic/Pump.java`: Fueling bay/pump model tracking busy/idle state, served vehicle count, active ticks, remaining ticks, and completion progress.
* `src/logic/GasStationSimulator.java`: Core simulation engine managing the `maxTicks` horizon, seeded arrival generation (`Random(seed)`), aggregate statistics, and the final report builder.
* `src/ui/StationPanel.java`: Custom `JPanel` canvas rendering the blueprint grid, animated scanline, pump bays, FIFO dispatch conduit, queue slots, and circular array pointers.
* `src/ui/StationFrame.java`: Main Swing window wiring controls, simulation and animation timers, the event log, the bottom telemetry bar, and the final report dialog.

## Compile and Run

```bash
javac -encoding UTF-8 -d out src/logic/*.java src/ui/*.java
java -cp out ui.StationFrame
```

## Controls and Parameters

* **Start / Pause**: Starts or pauses automatic tick execution (opens the final report dialog once the horizon completes).
* **Step**: Advances the simulation by exactly one tick manually.
* **Finish & Report**: Stops the simulation and displays the final text telemetry report.
* **Reset**: Increments `seed`, instantiates a fresh simulator, and clears the event log.
* **Pumps / Cap / Ticks / Speed**: Configures pump count, queue capacity, simulation horizon, and timer speed.

## Heavy Queue Scenario

To observe sustained queue buildup, higher wait times, and vehicle drops (`DROP`):

* Set **Pumps** to `1` or `2`.
* Increase queue **Cap** (for example, `30` to `80`).
* Raise **Ticks** (for example, `300` or higher).
* For heavier load in code, increase `minServiceTicks` / `maxServiceTicks` or `arrivalProbability` in `StationFrame.initSimulator()`.