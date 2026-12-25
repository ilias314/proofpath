package app.proofpath.readiness;

public enum Importance {
    MUST(2), NICE(1);

    private final int weight;

    Importance(int weight) {
        this.weight = weight;
    }

    public int weight() {
        return weight;
    }
}
