package app.proofpath.readiness;

/** Ordered from weakest to strongest. */
public enum SkillLevel {
    CLAIMED, TESTED, DEMONSTRATED;

    /** A claim alone does not count towards readiness. */
    public boolean isProven() {
        return this != CLAIMED;
    }
}
