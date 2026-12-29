package logic;

public enum ScaleMode {
    HALF("size / 2 - Normal");

    private final String label;

    ScaleMode(String label) {
        this.label = label;
    }

    public double nextSize(double currentSize) {
        return currentSize / 2.0;
    }

    @Override
    public String toString() {
        return label;
    }
}