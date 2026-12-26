package logic;

public class Pump {
    public final int id;
    private Vehicle currentVehicle;
    private int totalTicksForCurrent;
    private int remainingTicks;
    private int busyTicks;
    private int servedCount;

    public Pump(int id) {
        this.id = id;
    }

    public boolean isBusy() {
        return currentVehicle != null;
    }

    public void assign(Vehicle v, int currentTick) {
        this.currentVehicle = v;
        this.totalTicksForCurrent = Math.max(1, v.serviceDuration);
        this.remainingTicks = this.totalTicksForCurrent;
        v.startServiceTick = currentTick;
        v.assignedPumpId = this.id;
        this.servedCount++;
    }

    public void tick() {
        if (!isBusy()) {
            return;
        }
        busyTicks++;
        remainingTicks--;
        if (remainingTicks <= 0) {
            currentVehicle = null;
            remainingTicks = 0;
            totalTicksForCurrent = 0;
        }
    }

    public double getProgress() {
        if (!isBusy() || totalTicksForCurrent <= 0) {
            return 0.0;
        }
        return (double) (totalTicksForCurrent - remainingTicks) / totalTicksForCurrent;
    }

    public Vehicle getCurrentVehicle() {
        return currentVehicle;
    }

    public int getRemainingTicks() {
        return remainingTicks;
    }

    public int getBusyTicks() {
        return busyTicks;
    }

    public int getServedCount() {
        return servedCount;
    }
}