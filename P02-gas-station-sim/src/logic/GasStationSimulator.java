package logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class GasStationSimulator {
    public enum ServiceScenario {
        SCENARIO_1_NORMAL_2MIN("Scenario 1: Normal Service (mean=2, var=0.5)"),
        SCENARIO_2_RATIO_3_TO_1("Scenario 2: 3:1 Ratio + Fixed Overhead");

        public final String label;

        ServiceScenario(String label) {
            this.label = label;
        }
    }

    public record StepSummary(
            int tick,
            int arrivedCount,
            int rejectedCount,
            int completedCount,
            String eventLog,
            boolean finished
    ) {}

    public record BatchSummary(
            int runs,
            ServiceScenario scenario,
            double meanAvgWait,
            double meanMaxWait,
            double meanStdWait,
            double meanQueueLength,
            int peakQueueLength,
            double meanRemainingQueue,
            double[] meanPumpUtilizations,
            double[] hourlyQueueLengths,
            double[] hourlyWaitTimes
    ) {}

    private final VehicleQueue queue;
    private final Pump[] pumps;
    private final Random rng;

    private final int maxTicks;
    private final int maxQueueCapacity;
    private final ServiceScenario scenario;
    private final double fuelMean;
    private final double fuelStdDev;
    private final long seed;

    private int currentTick;
    private int nextArrivalCountdown;
    private int nextVehicleId = 1;
    private int totalArrivals;
    private int totalRejected;
    private int totalCompleted;
    private long totalWaitTicks;
    private int maxWaitTicks;
    private int maxQueueLength;
    private long queueLengthSum;
    private final List<Integer> observedWaits = new ArrayList<>();
    private final double[] hourlyQueueSum;
    private final int[] hourlyQueueSamples;
    private final double[] hourlyWaitSum;
    private final int[] hourlyWaitCount;
    private String lastEvent = "STANDBY // AWAITING TICK";

    public GasStationSimulator(
            int pumpCount,
            int maxQueueCapacity,
            int maxTicks,
            ServiceScenario scenario,
            long seed
    ) {
        this(pumpCount, maxQueueCapacity, maxTicks, scenario, 35.0, 10.0, seed);
    }

    public GasStationSimulator(
            int pumpCount,
            int maxQueueCapacity,
            int maxTicks,
            ServiceScenario scenario,
            double fuelMean,
            double fuelStdDev,
            long seed
    ) {
        int safePumps = Math.max(1, pumpCount);
        this.maxQueueCapacity = Math.max(1, maxQueueCapacity);
        this.maxTicks = Math.max(10, maxTicks);
        this.scenario = scenario == null ? ServiceScenario.SCENARIO_1_NORMAL_2MIN : scenario;
        this.fuelMean = Math.max(5.0, fuelMean);
        this.fuelStdDev = Math.max(0.5, fuelStdDev);
        this.seed = seed;
        this.rng = new Random(seed);

        this.queue = new VehicleQueue(Math.min(256, this.maxQueueCapacity));
        this.pumps = new Pump[safePumps];
        for (int i = 0; i < safePumps; i++) {
            this.pumps[i] = new Pump(i + 1);
        }

        int hours = (this.maxTicks + 59) / 60;
        this.hourlyQueueSum = new double[hours];
        this.hourlyQueueSamples = new int[hours];
        this.hourlyWaitSum = new double[hours];
        this.hourlyWaitCount = new int[hours];
        this.nextArrivalCountdown = sampleInterarrivalMinutes();
    }

    public boolean isFinished() {
        return currentTick >= maxTicks;
    }

    private int sampleInterarrivalMinutes() {
        double halfWidth = Math.sqrt(6.0) / 2.0;
        double a = 1.0 - halfWidth;
        double b = 1.0 + halfWidth;
        double sample = a + rng.nextDouble() * (b - a);
        double clamped = Math.max(0.0, sample);
        return (int) Math.round(clamped);
    }

    private int sampleFuelDemand() {
        double val;
        do {
            val = fuelMean + rng.nextGaussian() * fuelStdDev;
        } while (val <= 1.0);
        return (int) Math.round(val);
    }

    private int sampleServiceDuration(int fuelLiters) {
        if (scenario == ServiceScenario.SCENARIO_1_NORMAL_2MIN) {
            double dur = 2.0 + rng.nextGaussian() * Math.sqrt(0.5);
            return Math.max(1, (int) Math.round(dur));
        } else {
            double fueling = Math.max(1.0, fuelLiters / 12.0);
            double overhead = fueling / 3.0;
            return Math.max(1, (int) Math.round(fueling + overhead));
        }
    }

    public StepSummary step() {
        if (isFinished()) {
            return new StepSummary(currentTick, 0, 0, 0, "SCAN COMPLETE // WINDOW CLOSED", true);
        }

        currentTick++;
        int hourIdx = Math.min(hourlyQueueSum.length - 1, (currentTick - 1) / 60);

        StringBuilder log = new StringBuilder();
        log.append(String.format("T-%04d (%s)", currentTick, formatClock(currentTick)));

        int arrived = 0;
        int rejected = 0;
        int completed = 0;

        if (nextArrivalCountdown <= 0) {
            arrived = 1;
            totalArrivals++;
            int fuel = sampleFuelDemand();
            int duration = sampleServiceDuration(fuel);
            Vehicle v = new Vehicle(nextVehicleId++, currentTick, fuel, duration);

            if (queue.size() < maxQueueCapacity) {
                queue.enqueue(v);
                log.append(" | +V").append(v.id).append(" (").append(fuel).append("L, srv=").append(duration).append("m)");
            } else {
                rejected = 1;
                totalRejected++;
                log.append(" | !DROP V").append(v.id).append(" (FULL)");
            }
            nextArrivalCountdown = sampleInterarrivalMinutes();
        } else {
            nextArrivalCountdown--;
        }

        int qSize = queue.size();
        queueLengthSum += qSize;
        hourlyQueueSum[hourIdx] += qSize;
        hourlyQueueSamples[hourIdx]++;
        if (qSize > maxQueueLength) {
            maxQueueLength = qSize;
        }

        for (Pump pump : pumps) {
            if (!pump.isBusy() && !queue.isEmpty()) {
                Vehicle next = queue.dequeue();
                int wait = currentTick - next.arrivalTick;
                totalWaitTicks += wait;
                observedWaits.add(wait);
                hourlyWaitSum[hourIdx] += wait;
                hourlyWaitCount[hourIdx]++;
                if (wait > maxWaitTicks) {
                    maxWaitTicks = wait;
                }
                pump.assign(next, currentTick);
                log.append(" | V").append(next.id).append("->P").append(pump.id);
            }
        }

        for (Pump pump : pumps) {
            if (pump.isBusy()) {
                Vehicle active = pump.getCurrentVehicle();
                pump.tick();
                if (!pump.isBusy()) {
                    completed++;
                    totalCompleted++;
                    log.append(" | DONE V").append(active.id).append("@P").append(pump.id);
                }
            }
        }

        boolean finishedNow = isFinished();
        if (finishedNow) {
            log.append(" | [COMPLETE]");
        }

        lastEvent = log.toString();
        return new StepSummary(currentTick, arrived, rejected, completed, lastEvent, finishedNow);
    }

    public static String formatClock(int minuteFromStart) {
        int totalMinutes = 8 * 60 + minuteFromStart;
        int dayOffset = totalMinutes / (24 * 60);
        int hour = (totalMinutes % (24 * 60)) / 60;
        int minute = totalMinutes % 60;
        return String.format("%02d:%02d%s", hour, minute, dayOffset > 0 ? "+1d" : "");
    }

    public String buildReport() {
        double rejectionRate = totalArrivals == 0 ? 0.0 : (totalRejected * 100.0) / totalArrivals;
        double throughput = currentTick == 0 ? 0.0 : (double) totalCompleted / currentTick;

        StringBuilder sb = new StringBuilder();
        sb.append("=== GAS STATION SIMULATION REPORT (PDF SPEC) ===\n");
        sb.append(String.format("Seed              : %d%n", seed));
        sb.append(String.format("Scenario          : %s%n", scenario.label));
        sb.append(String.format("Horizon Completed : %d / %d min (08:00 -> %s)%n",
                currentTick, maxTicks, formatClock(currentTick)));
        sb.append(String.format("Active Pumps      : %d%n", pumps.length));
        sb.append(String.format("Queue Capacity    : %d (Mean: %.2f, Peak: %d)%n",
                maxQueueCapacity, getAverageQueueLength(), maxQueueLength));
        sb.append(String.format("Total Arrivals    : %d%n", totalArrivals));
        sb.append(String.format("Completed Service : %d%n", totalCompleted));
        sb.append(String.format("Rejected (Full)   : %d (%.1f%%)%n", totalRejected, rejectionRate));
        sb.append(String.format("Remaining in Queue: %d%n", queue.size()));
        sb.append(String.format("Average Wait      : %.2f min%n", getAverageWaitTicks()));
        sb.append(String.format("Max Wait          : %d min%n", maxWaitTicks));
        sb.append(String.format("Std Dev Wait      : %.2f min%n", getStdDevWaitTicks()));
        sb.append(String.format("Avg Pump Util.    : %.1f%%%n", getAveragePumpUtilization()));
        sb.append(String.format("Throughput        : %.3f vehicles/min%n", throughput));
        sb.append("\n--- Per-Pump Breakdown ---\n");
        for (Pump p : pumps) {
            double util = currentTick == 0 ? 0.0 : (p.getBusyTicks() * 100.0) / currentTick;
            sb.append(String.format("Pump #%d | Served: %d | Busy: %d min | Util: %.1f%%%n",
                    p.id, p.getServedCount(), p.getBusyTicks(), util));
        }
        return sb.toString();
    }

    public static BatchSummary runBatch(
            int runs,
            int pumpCount,
            int maxQueueCapacity,
            int maxTicks,
            ServiceScenario scenario,
            long baseSeed
    ) {
        int safeRuns = Math.max(1, runs);
        double sumAvgWait = 0, sumMaxWait = 0, sumStdWait = 0, sumAvgQ = 0, sumRemQ = 0;
        int peakQ = 0;
        double[] pumpUtilSum = new double[Math.max(1, pumpCount)];
        int hours = (Math.max(10, maxTicks) + 59) / 60;
        double[] hourlyQ = new double[hours];
        double[] hourlyW = new double[hours];

        for (int r = 0; r < safeRuns; r++) {
            GasStationSimulator sim = new GasStationSimulator(
                    pumpCount, maxQueueCapacity, maxTicks, scenario, baseSeed + r
            );
            while (!sim.isFinished()) {
                sim.step();
            }
            sumAvgWait += sim.getAverageWaitTicks();
            sumMaxWait += sim.getMaxWaitTicks();
            sumStdWait += sim.getStdDevWaitTicks();
            sumAvgQ += sim.getAverageQueueLength();
            sumRemQ += sim.getQueueSize();
            if (sim.getMaxQueueLength() > peakQ) {
                peakQ = sim.getMaxQueueLength();
            }
            for (int i = 0; i < sim.pumps.length; i++) {
                double util = (sim.pumps[i].getBusyTicks() * 100.0) / sim.maxTicks;
                pumpUtilSum[i] += util;
            }
            for (int h = 0; h < hours; h++) {
                hourlyQ[h] += sim.hourlyQueueSamples[h] == 0 ? 0.0 : sim.hourlyQueueSum[h] / sim.hourlyQueueSamples[h];
                hourlyW[h] += sim.hourlyWaitCount[h] == 0 ? 0.0 : sim.hourlyWaitSum[h] / sim.hourlyWaitCount[h];
            }
        }

        for (int i = 0; i < pumpUtilSum.length; i++) pumpUtilSum[i] /= safeRuns;
        for (int h = 0; h < hours; h++) {
            hourlyQ[h] /= safeRuns;
            hourlyW[h] /= safeRuns;
        }

        return new BatchSummary(
                safeRuns,
                scenario,
                sumAvgWait / safeRuns,
                sumMaxWait / safeRuns,
                sumStdWait / safeRuns,
                sumAvgQ / safeRuns,
                peakQ,
                sumRemQ / safeRuns,
                pumpUtilSum,
                hourlyQ,
                hourlyW
        );
    }

    public int getCurrentTick() { return currentTick; }
    public int getMaxTicks() { return maxTicks; }
    public int getMaxQueueCapacity() { return maxQueueCapacity; }
    public ServiceScenario getScenario() { return scenario; }
    public int getQueueSize() { return queue.size(); }
    public int getQueueHeadIndex() { return queue.headIndex(); }
    public int getQueueTailIndex() { return queue.tailIndex(); }
    public String getLastEvent() { return lastEvent; }
    public Vehicle[] getQueueSnapshot() { return queue.snapshot(); }
    public Pump[] getPumps() { return pumps; }
    public int getTotalArrivals() { return totalArrivals; }
    public int getTotalRejected() { return totalRejected; }
    public int getTotalCompleted() { return totalCompleted; }
    public int getMaxQueueLength() { return maxQueueLength; }
    public int getMaxWaitTicks() { return maxWaitTicks; }

    public double getAverageQueueLength() {
        return currentTick == 0 ? 0.0 : (double) queueLengthSum / currentTick;
    }

    public double getAverageWaitTicks() {
        if (observedWaits.isEmpty()) {
            return 0.0;
        }
        return (double) totalWaitTicks / observedWaits.size();
    }

    public double getStdDevWaitTicks() {
        if (observedWaits.size() < 2) {
            return 0.0;
        }
        double mean = getAverageWaitTicks();
        double sqSum = 0.0;
        for (int w : observedWaits) {
            double diff = w - mean;
            sqSum += diff * diff;
        }
        return Math.sqrt(sqSum / (observedWaits.size() - 1));
    }

    public double getAveragePumpUtilization() {
        if (currentTick == 0) {
            return 0.0;
        }
        int sumBusy = 0;
        for (Pump pump : pumps) {
            sumBusy += pump.getBusyTicks();
        }
        return (sumBusy * 100.0) / (currentTick * pumps.length);
    }

    public double[] getHourlyQueueAverages() {
        double[] out = new double[hourlyQueueSum.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = hourlyQueueSamples[i] == 0 ? 0.0 : hourlyQueueSum[i] / hourlyQueueSamples[i];
        }
        return out;
    }

    public double[] getHourlyWaitAverages() {
        double[] out = new double[hourlyWaitSum.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = hourlyWaitCount[i] == 0 ? 0.0 : hourlyWaitSum[i] / hourlyWaitCount[i];
        }
        return out;
    }
}