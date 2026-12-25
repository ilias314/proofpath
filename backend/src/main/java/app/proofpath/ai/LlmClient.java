package app.proofpath.ai;

/** The provider boundary. Only implementations of this import a provider SDK. */
interface LlmClient {

    <T> LlmResponse<T> generate(LlmRequest request, Class<T> outputType);
}
