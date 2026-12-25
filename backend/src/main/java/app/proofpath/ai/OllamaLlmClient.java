package app.proofpath.ai;

import app.proofpath.common.ApiException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** A model running on the user's own computer: free, and nothing leaves the machine. */
@Component
@ConditionalOnProperty(name = "proofpath.ai.provider", havingValue = "ollama", matchIfMissing = true)
class OllamaLlmClient implements LlmClient {

    /** Room for the catalog, the longest posting and the answer. Ollama cuts off silently beyond it. */
    private static final int CONTEXT_TOKENS = 12_288;
    private static final int MAX_ANSWER_TOKENS = 4_000;

    record Message(String role, String content) {
    }

    record ChatResponse(Message message, String done_reason, long prompt_eval_count, long eval_count) {
    }

    private final RestClient http;
    private final JsonMapper json;

    OllamaLlmClient(AiProperties properties, JsonMapper json) {
        var client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        var requests = new JdkClientHttpRequestFactory(client);
        // The first call loads the model, which can take minutes on a slow machine.
        requests.setReadTimeout(Duration.ofMinutes(5));
        this.http = RestClient.builder().baseUrl(properties.ollamaUrl()).requestFactory(requests).build();
        this.json = json;
    }

    @Override
    public <T> LlmResponse<T> generate(LlmRequest request, Class<T> outputType) {
        var body = Map.of(
                "model", request.model(),
                "stream", false,
                "format", JsonSchemas.of(outputType),
                "messages", List.of(
                        new Message("system", request.system()), new Message("user", request.input())),
                "options", Map.of(
                        "temperature", 0,
                        "num_ctx", CONTEXT_TOKENS,
                        "num_predict", Math.min(request.maxTokens(), MAX_ANSWER_TOKENS)));
        ChatResponse response;
        try {
            response = http.post().uri("/api/chat").contentType(MediaType.APPLICATION_JSON)
                    .body(body).retrieve().body(ChatResponse.class);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ApiException(HttpStatus.CONFLICT, "AI_MODEL_MISSING",
                    "Ollama does not have this model. Run: ollama pull " + request.model());
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_UNAVAILABLE",
                    "Ollama did not answer. Start Ollama and try again, or add requirements by hand.");
        }
        var usage = new LlmResponse.Usage(response.prompt_eval_count(), response.eval_count(), 0, 0);
        if ("stop".equals(response.done_reason()) && response.message() != null) {
            try {
                return new LlmResponse<>(LlmResponse.Outcome.OK,
                        json.readValue(response.message().content(), outputType), usage, "stop");
            } catch (JacksonException exception) {
                return new LlmResponse<>(LlmResponse.Outcome.UNUSABLE, null, usage, "invalid_json");
            }
        }
        return new LlmResponse<>(LlmResponse.Outcome.UNUSABLE, null, usage, response.done_reason());
    }
}
