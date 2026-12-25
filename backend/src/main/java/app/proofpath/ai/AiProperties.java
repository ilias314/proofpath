package app.proofpath.ai;

import java.math.BigDecimal;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Model ids and prices are configuration, not code.
 *
 * @param prices US dollars per million tokens, by model id
 */
@ConfigurationProperties("proofpath.ai")
record AiProperties(Provider provider, String apiKey, String baseUrl, String anthropicModel,
        String ollamaUrl, String ollamaModel, Map<String, Price> prices) {

    enum Provider {
        OLLAMA, ANTHROPIC
    }

    record Price(BigDecimal input, BigDecimal output) {
    }

    boolean isLocal() {
        return provider == Provider.OLLAMA;
    }

    String model() {
        return isLocal() ? ollamaModel : anthropicModel;
    }

    /** A local model needs no key. */
    boolean isReady() {
        return isLocal() || hasKey();
    }

    boolean hasKey() {
        return apiKey != null && !apiKey.isBlank();
    }

    Price price(String model) {
        Price price = prices.get(model);
        if (price == null) {
            throw new IllegalStateException("No price is configured for model " + model);
        }
        return price;
    }
}
