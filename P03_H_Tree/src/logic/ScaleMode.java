package logic;

public enum ScaleMode {
    SQRT_2("L / sqrt(2) - Standard"),
    HALF("L / 2 - Compact");

    private final String label;

    ScaleMode(String label) {
        this.label = label;
    }

    public double nextLength(double currentLength) {
        return switch (this) {
            case SQRT_2 -> currentLength / Math.sqrt(2.0);
            case HALF -> currentLength / 2.0;
        };
    }

    @Override
    public String toString() {
        return label;
    }
}