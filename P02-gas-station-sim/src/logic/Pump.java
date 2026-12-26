package logic;

public class Pump {
    public final int id;
    private Vehicle currentVehicle;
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
        this.remainingTicks = v.serviceDuration;
        v.startServiceTick = currentTick;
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
        }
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