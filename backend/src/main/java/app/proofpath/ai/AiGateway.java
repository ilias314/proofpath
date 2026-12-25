package app.proofpath.ai;

import app.proofpath.common.ApiException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** The only way other modules reach a model: key check, cap, call, cost log, one retry. */
@Service
@EnableConfigurationProperties(AiProperties.class)
public class AiGateway {

    private final LlmClient client;
    private final BudgetService budget;
    private final AiProperties properties;

    AiGateway(LlmClient client, BudgetService budget, AiProperties properties) {
        this.client = client;
        this.budget = budget;
        this.properties = properties;
    }

    public String postingModel() {
        return properties.model();
    }

    public <T> T generate(LlmRequest request, Class<T> outputType) {
        if (!properties.isReady()) {
            throw new ApiException(HttpStatus.CONFLICT, "AI_KEY_MISSING",
                    "No API key is set. Add ANTHROPIC_API_KEY to your .env file and restart. "
                            + "You can still add requirements by hand.");
        }
        for (int attempt = 1; attempt <= 2; attempt++) {
            var response = call(request, outputType);
            switch (response.outcome()) {
                case OK -> {
                    return response.value();
                }
                case REFUSED -> throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "AI_REFUSED",
                        "The model declined this step. You can add requirements by hand.");
                case UNUSABLE -> {
                    // Retried once below.
                }
            }
        }
        throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_FAILED",
                "The model did not return a usable answer. Try again, or add requirements by hand.");
    }

    private <T> LlmResponse<T> call(LlmRequest request, Class<T> outputType) {
        var estimate = budget.estimate(request);
        budget.reserve(estimate);
        try {
            var response = client.generate(request, outputType);
            budget.record(request, response);
            return response;
        } finally {
            budget.release(estimate);
        }
    }
}
