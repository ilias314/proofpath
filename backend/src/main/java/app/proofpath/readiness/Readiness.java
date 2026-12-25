package app.proofpath.readiness;

/**
 * @param score 0 to 100, or null when nothing could be mapped
 */
public record Readiness(Integer score, int mustMet, int mustTotal, int demonstrated, int unmapped) {
}
