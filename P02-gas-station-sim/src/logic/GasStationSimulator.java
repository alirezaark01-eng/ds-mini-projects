package logic;

import java.util.Random;

public class GasStationSimulator {
    public record StepSummary(
            int tick,
            int arrivedCount,
            int rejectedCount,
            int completedCount,
            String eventLog,
            boolean finished
    ) {}

    private final VehicleQueue queue;
    private final Pump[] pumps;
    private final Random rng;

    private final int maxTicks;
    private final int maxQueueCapacity;
    private final double arrivalProbability;
    private final int minServiceTicks;
    private final int maxServiceTicks;

    private int currentTick;
    private int nextVehicleId = 1;
    private int totalArrivals;
    private int totalRejected;
    private int totalCompleted;
    private int totalWaitTicks;
    private int maxWaitTicks;
    private int maxQueueLength;
    private String lastEvent = "STANDBY // AWAITING TICK";

    public GasStationSimulator(
            int pumpCount,
            int maxQueueCapacity,
            int maxTicks,
            double arrivalProbability,
            int minServiceTicks,
            int maxServiceTicks,
            long seed
    ) {
        int safePumps = Math.max(1, pumpCount);
        this.maxQueueCapacity = Math.max(1, maxQueueCapacity);
        this.maxTicks = Math.max(10, maxTicks);
        this.arrivalProbability = Math.max(0.0, Math.min(1.0, arrivalProbability));
        this.minServiceTicks = Math.max(1, minServiceTicks);
        this.maxServiceTicks = Math.max(this.minServiceTicks, maxServiceTicks);
        this.rng = new Random(seed);

        this.queue = new VehicleQueue(Math.min(256, this.maxQueueCapacity));
        this.pumps = new Pump[safePumps];
        for (int i = 0; i < safePumps; i++) {
            this.pumps[i] = new Pump(i + 1);
        }
    }

    public boolean isFinished() {
        return currentTick >= maxTicks;
    }

    public StepSummary step() {
        if (isFinished()) {
            return new StepSummary(currentTick, 0, 0, 0, "SCAN COMPLETE // WINDOW CLOSED", true);
        }

        currentTick++;
        StringBuilder log = new StringBuilder();
        log.append(String.format("T-%03d", currentTick));

        int arrived = 0;
        int rejected = 0;
        int completed = 0;

        if (rng.nextDouble() < arrivalProbability) {
            arrived = 1;
            totalArrivals++;
            int duration = minServiceTicks + rng.nextInt(maxServiceTicks - minServiceTicks + 1);
            Vehicle v = new Vehicle(nextVehicleId++, currentTick, duration);

            if (queue.size() < maxQueueCapacity) {
                queue.enqueue(v);
                log.append(" | +V").append(v.id).append(" (srv=").append(duration).append(")");
            } else {
                rejected = 1;
                totalRejected++;
                log.append(" | !DROP V").append(v.id).append(" (FULL)");
            }
        }

        if (queue.size() > maxQueueLength) {
            maxQueueLength = queue.size();
        }

        for (Pump pump : pumps) {
            if (!pump.isBusy() && !queue.isEmpty()) {
                Vehicle next = queue.dequeue();
                int wait = currentTick - next.arrivalTick;
                totalWaitTicks += wait;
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

    public String buildReport() {
        double rejectionRate = totalArrivals == 0 ? 0.0 : (totalRejected * 100.0) / totalArrivals;
        double throughput = currentTick == 0 ? 0.0 : (double) totalCompleted / currentTick;

        StringBuilder sb = new StringBuilder();
        sb.append("=== ROBOTIC TELEMETRY SIMULATION REPORT ===\n");
        sb.append(String.format("Horizon Completed : %d / %d ticks%n", currentTick, maxTicks));
        sb.append(String.format("Active Pumps      : %d%n", pumps.length));
        sb.append(String.format("Queue Capacity    : %d (Peak length: %d)%n", maxQueueCapacity, maxQueueLength));
        sb.append(String.format("Total Arrivals    : %d%n", totalArrivals));
        sb.append(String.format("Completed Service : %d%n", totalCompleted));
        sb.append(String.format("Rejected (Full)   : %d (%.1f%%)%n", totalRejected, rejectionRate));
        sb.append(String.format("Remaining in Queue: %d%n", queue.size()));
        sb.append(String.format("Average Wait      : %.2f ticks%n", getAverageWaitTicks()));
        sb.append(String.format("Max Wait          : %d ticks%n", maxWaitTicks));
        sb.append(String.format("Avg Pump Util.    : %.1f%%%n", getAveragePumpUtilization()));
        sb.append(String.format("Throughput        : %.2f vehicles/tick%n", throughput));
        sb.append("\n--- Per-Pump Breakdown ---\n");
        for (Pump p : pumps) {
            double util = currentTick == 0 ? 0.0 : (p.getBusyTicks() * 100.0) / currentTick;
            sb.append(String.format("Pump #%d | Served: %d | Busy: %d ticks | Util: %.1f%%%n",
                    p.id, p.getServedCount(), p.getBusyTicks(), util));
        }
        return sb.toString();
    }

    public int getCurrentTick() { return currentTick; }
    public int getMaxTicks() { return maxTicks; }
    public int getMaxQueueCapacity() { return maxQueueCapacity; }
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

    public double getAverageWaitTicks() {
        int accounted = totalCompleted + countBusyVehicles();
        if (accounted == 0) {
            return 0.0;
        }
        return (double) totalWaitTicks / accounted;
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

    private int countBusyVehicles() {
        int count = 0;
        for (Pump pump : pumps) {
            if (pump.isBusy()) {
                count++;
            }
        }
        return count;
    }
}