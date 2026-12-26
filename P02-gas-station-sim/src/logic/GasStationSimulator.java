package logic;

import java.util.Random;

public class GasStationSimulator {
    public record StepSummary(
            int tick,
            int arrivedCount,
            int rejectedCount,
            int completedCount,
            String eventLog
    ) {}

    private final VehicleQueue queue;
    private final Pump[] pumps;
    private final Random rng;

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

    public GasStationSimulator(
            int pumpCount,
            int maxQueueCapacity,
            double arrivalProbability,
            int minServiceTicks,
            int maxServiceTicks,
            long seed
    ) {
        int safePumps = Math.max(1, pumpCount);
        this.maxQueueCapacity = Math.max(1, maxQueueCapacity);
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

    public StepSummary step() {
        currentTick++;
        StringBuilder log = new StringBuilder();
        log.append("t=").append(currentTick);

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
                log.append(" | ARRIVE V").append(v.id).append(" (srv=").append(duration).append(")");
            } else {
                rejected = 1;
                totalRejected++;
                log.append(" | REJECT V").append(v.id).append(" (queue full)");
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
                log.append(" | ASSIGN V").append(next.id).append("->P").append(pump.id);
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

        return new StepSummary(currentTick, arrived, rejected, completed, log.toString());
    }

    public int getCurrentTick() {
        return currentTick;
    }

    public int getQueueSize() {
        return queue.size();
    }

    public Vehicle[] getQueueSnapshot() {
        return queue.snapshot();
    }

    public Pump[] getPumps() {
        return pumps;
    }

    public int getTotalArrivals() {
        return totalArrivals;
    }

    public int getTotalRejected() {
        return totalRejected;
    }

    public int getTotalCompleted() {
        return totalCompleted;
    }

    public int getMaxQueueLength() {
        return maxQueueLength;
    }

    public int getMaxWaitTicks() {
        return maxWaitTicks;
    }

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