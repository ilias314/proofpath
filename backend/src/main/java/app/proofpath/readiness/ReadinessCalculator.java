package app.proofpath.readiness;

import java.util.List;

/**
 * score = 100 x (weight of requirements at tested or demonstrated) / (weight of all mapped requirements).
 * See docs/PRD.md, section 7.
 */
public final class ReadinessCalculator {

    /**
     * @param level the student's level for the mapped skill, or null when there is no evidence
     */
    public record Item(Importance importance, boolean mapped, SkillLevel level) {
    }

    private ReadinessCalculator() {
    }

    public static Readiness calculate(List<Item> items) {
        int total = 0;
        int proven = 0;
        int mustMet = 0;
        int mustTotal = 0;
        int demonstrated = 0;
        int unmapped = 0;
        for (Item item : items) {
            if (!item.mapped()) {
                unmapped++;
                continue;
            }
            boolean met = item.level() != null && item.level().isProven();
            total += item.importance().weight();
            if (met) {
                proven += item.importance().weight();
            }
            if (item.importance() == Importance.MUST) {
                mustTotal++;
                if (met) {
                    mustMet++;
                }
            }
            if (item.level() == SkillLevel.DEMONSTRATED) {
                demonstrated++;
            }
        }
        Integer score = total == 0 ? null : Math.round(100f * proven / total);
        return new Readiness(score, mustMet, mustTotal, demonstrated, unmapped);
    }
}
