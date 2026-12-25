package app.proofpath.ai;

/**
 * @param flow      short name used in the cost log
 * @param maxTokens upper limit on the answer, also used to estimate the cost
 */
public record LlmRequest(String flow, String model, String system, String input, int maxTokens, Effort effort) {
}
