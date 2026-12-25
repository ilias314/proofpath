package app.proofpath.ai;

/**
 * @param value null unless the outcome is {@link Outcome#OK}
 */
record LlmResponse<T>(Outcome outcome, T value, Usage usage, String stopReason) {

    enum Outcome {
        OK, REFUSED, UNUSABLE
    }

    record Usage(long input, long output, long cacheRead, long cacheWrite) {
    }
}
