package app.proofpath.ai;

import app.proofpath.common.ApiException;
import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicInvalidDataException;
import com.anthropic.errors.PermissionDeniedException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredOutputConfig;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "proofpath.ai.provider", havingValue = "anthropic")
class AnthropicLlmClient implements LlmClient {

    private final AiProperties properties;
    private volatile AnthropicClient client;

    AnthropicLlmClient(AiProperties properties) {
        this.properties = properties;
    }

    @Override
    public <T> LlmResponse<T> generate(LlmRequest request, Class<T> outputType) {
        var params = MessageCreateParams.builder()
                .model(request.model())
                .maxTokens(request.maxTokens())
                .system(request.system())
                .outputConfig(StructuredOutputConfig.<T>builder()
                        .format(outputType)
                        .effort(OutputConfig.Effort.of(request.effort().name().toLowerCase(java.util.Locale.ROOT)))
                        .build())
                .addUserMessage(request.input())
                .build();
        try {
            return read(client().messages().create(params));
        } catch (UnauthorizedException | PermissionDeniedException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "AI_KEY_INVALID",
                    "The API key was rejected. Check ANTHROPIC_API_KEY in your .env file.");
        } catch (RateLimitException exception) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "AI_RATE_LIMITED",
                    "The AI service is busy. Try again in a minute.");
        } catch (AnthropicException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_FAILED",
                    "The AI service could not be reached or returned an error. Try again.");
        }
    }

    /** The stop reason is checked before parsing: a cut-off or declined answer is not data. */
    private static <T> LlmResponse<T> read(StructuredMessage<T> message) {
        var raw = message.usage();
        var usage = new LlmResponse.Usage(raw.inputTokens(), raw.outputTokens(),
                raw.cacheReadInputTokens().orElse(0L), raw.cacheCreationInputTokens().orElse(0L));
        var stop = message.stopReason().orElse(null);
        String stopName = stop == null ? null : stop.asString();
        if (StopReason.REFUSAL.equals(stop)) {
            return new LlmResponse<>(LlmResponse.Outcome.REFUSED, null, usage, stopName);
        }
        if (StopReason.END_TURN.equals(stop)) {
            try {
                var value = message.content().stream()
                        .flatMap(block -> block.text().stream())
                        .reduce((earlier, later) -> later)
                        .map(text -> text.text());
                if (value.isPresent()) {
                    return new LlmResponse<>(LlmResponse.Outcome.OK, value.get(), usage, stopName);
                }
            } catch (AnthropicInvalidDataException exception) {
                return new LlmResponse<>(LlmResponse.Outcome.UNUSABLE, null, usage, "invalid_json");
            }
        }
        return new LlmResponse<>(LlmResponse.Outcome.UNUSABLE, null, usage, stopName);
    }

    private AnthropicClient client() {
        var current = client;
        if (current == null) {
            var builder = AnthropicOkHttpClient.builder().apiKey(properties.apiKey());
            if (properties.baseUrl() != null && !properties.baseUrl().isBlank()) {
                builder.baseUrl(properties.baseUrl());
            }
            client = current = builder.build();
        }
        return current;
    }
}
