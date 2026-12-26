# P02: Gas Station Simulation (Circular Queue / FIFO)

An interactive, minute-by-minute discrete-event simulation of a gas station built in Java (Swing), backed by a **Circular Queue (FIFO)** data structure and aligned with the updated simulation engine, statistical distributions, dual service scenarios, 24-hour clock formatting, hourly profiling, and `Batch x25` stability runs.

## Key Features

- **Minute-by-Minute Horizon (`08:00` Clock):** Defaults to `1440` minutes (24 hours, with `+1d` rollover indicator via `formatClock`).
- **Circular Queue (`VehicleQueue`):** Array-backed FIFO buffer using modular `head` and `tail` pointers, dynamic `grow()`, `snapshot()` for safe UI rendering, and `headIndex()` / `tailIndex()` telemetry.
- **Statistical Distributions:**
    - **Inter-arrival time:** Uniform distribution with $\mu = 1.0$, $\sigma^2 = 0.5$ (width $= \sqrt{6} \approx 2.4495$), clamped at `0` and rounded to integer minutes.
    - **Fuel demand:** Normal distribution (default $\mu = 35.0\text{ L}$, $\sigma = 10.0\text{ L}$), rejecting/resampling values $\le 1.0\text{ L}$.
- **Dual Service Scenarios (`ServiceScenario`):**
    - `SCENARIO_1_NORMAL_2MIN`: Normal service duration with $\mu = 2.0$, $\sigma^2 = 0.5$ (clamped $\ge 1$ min).
    - `SCENARIO_2_RATIO_3_TO_1`: Fueling time scaled from demand (`fuelLiters / 12.0`, min `1.0`) plus a `3:1` ratio overhead (`fueling / 3.0`), clamped $\ge 1$ min.
- **Metrics & Reporting:**
    - Total arrivals, completed services, rejected vehicles (queue full), remaining queue size, mean/peak queue length, average/max wait time, sample standard deviation of wait time (`getStdDevWaitTicks`), throughput, and per-pump utilization.
    - **Hourly Profiling:** 60-minute buckets for average queue length and average wait time.
    - **Batch Stability (`Batch x25`):** Runs 25 consecutive seeds (`baseSeed + r`) via `GasStationSimulator.runBatch(...)` and aggregates mean wait, max wait, wait std dev, queue length, peak queue, remaining queue, pump utilizations, and hourly profiles.
- **Interactive HUD (`StationFrame` & `StationPanel`):** Live controls for **Start / Pause**, **Step**, **Finish & Report**, **Batch x25**, **Reset**, scenario selector, pump count (`1–6`), queue capacity (`1–200`), horizon minutes (`20–2880`), simulation speed slider, scrolling event log, and schematic circular-queue/pump telemetry.

## Project Structure

```text
src/
├── logic/
│   ├── Vehicle.java              # Vehicle entity, arrival/service metadata, wait-time calculation
│   ├── VehicleQueue.java         # Circular FIFO queue (enqueue, dequeue, peek, snapshot, grow)
│   ├── Pump.java                 # Pump state, assignment, tick countdown, progress, utilization
│   └── GasStationSimulator.java  # Core engine, scenarios, RNG sampling, hourly stats, runBatch
└── ui/
    ├── StationFrame.java         # Swing window, controls, dialogs, log & status bar
    └── StationPanel.java         # HUD canvas: clock, pump bays, FIFO conduit, head/tail pointers
```

## Build & Run

From the project root containing `src/`:

```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out ui.StationFrame
```

On Windows PowerShell:

```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName } > sources.txt
javac -encoding UTF-8 -d out "@sources.txt"
java -cp out ui.StationFrame
```

## Testing & Comparison Notes

- **Queue Capacity Boundaries:** Test small capacities (including `capacity = 1`) to verify rejection counting (`totalRejected`) and modular `head`/`tail` wrap-around without off-by-one errors.
- **Horizon Termination:** Confirm the timer stops cleanly at `maxTicks` (e.g., `1440`) and triggers the final report dialog once per run.
- **Fair Scenario Comparison:** Keep pump count, queue capacity, horizon, and initial `seed` identical when comparing `SCENARIO_1_NORMAL_2MIN` and `SCENARIO_2_RATIO_3_TO_1`, and prefer `Batch x25` over single-seed runs for stability conclusions.