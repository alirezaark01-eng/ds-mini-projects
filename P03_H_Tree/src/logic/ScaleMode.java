package logic;

public enum ScaleMode {
    HALF("size / 2 - Clean (SimpleAnimatedHtree)"),
    SQRT_2("size / sqrt(2) - Wide");

    private final String label;

    ScaleMode(String label) {
        this.label = label;
    }

    public double nextSize(double currentSize) {
        return switch (this) {
            case HALF -> currentSize / 2.0;
            case SQRT_2 -> currentSize / Math.sqrt(2.0);
        };
    }

    @Override
    public String toString() {
        return label;
    }
}