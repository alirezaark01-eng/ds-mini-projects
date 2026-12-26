package logic;

public class Vehicle {
    public final int id;
    public final int arrivalTick;
    public final int serviceDuration;
    public int startServiceTick = -1;
    public int assignedPumpId = -1;

    public Vehicle(int id, int arrivalTick, int serviceDuration) {
        this.id = id;
        this.arrivalTick = arrivalTick;
        this.serviceDuration = Math.max(1, serviceDuration);
    }

    public int getWaitTime() {
        if (startServiceTick < 0) {
            return 0;
        }
        return startServiceTick - arrivalTick;
    }
}