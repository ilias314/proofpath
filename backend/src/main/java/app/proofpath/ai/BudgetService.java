package app.proofpath.ai;

import app.proofpath.common.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The monthly cap: estimated before a call, priced from real usage after it. */
@Service
public class BudgetService {

    static final String MONTHLY_CAP_KEY = "ai.monthly_cap_usd";
    private static final BigDecimal MILLION = BigDecimal.valueOf(1_000_000);

    private final AppSettingRepository settings;
    private final AiCallRepository calls;
    private final AiProperties properties;
    /** Money set aside for calls that are running, so parallel calls cannot pass the cap together. */
    private BigDecimal reserved = BigDecimal.ZERO;

    BudgetService(AppSettingRepository settings, AiCallRepository calls, AiProperties properties) {
        this.settings = settings;
        this.calls = calls;
        this.properties = properties;
    }

    public BigDecimal monthlyCapUsd() {
        return new BigDecimal(setting().value());
    }

    /** Months are counted in UTC. */
    public BigDecimal spentThisMonthUsd() {
        return calls.costSince(LocalDate.now(ZoneOffset.UTC).withDayOfMonth(1)
                .atStartOfDay(ZoneOffset.UTC).toInstant());
    }

    @Transactional
    public void changeCap(BigDecimal cap) {
        setting().change(cap.toPlainString());
    }

    /** A deliberately high estimate: three characters per token and a full-length answer. */
    BigDecimal estimate(LlmRequest request) {
        long inputTokens = (request.system().length() + request.input().length()) / 3 + 500;
        return price(request.model(), inputTokens, request.maxTokens());
    }

    synchronized void reserve(BigDecimal estimate) {
        if (spentThisMonthUsd().add(reserved).add(estimate).compareTo(monthlyCapUsd()) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "AI_BUDGET_REACHED",
                    "This month's AI spending cap is reached. You can raise it in Settings.");
        }
        reserved = reserved.add(estimate);
    }

    synchronized void release(BigDecimal estimate) {
        reserved = reserved.subtract(estimate);
    }

    void record(LlmRequest request, LlmResponse<?> response) {
        var usage = response.usage();
        // Cache writes cost 1.25 times the input price and cache reads at most 0.1 times.
        long billedInput = usage.input() + Math.round(usage.cacheWrite() * 1.25 + usage.cacheRead() * 0.1);
        calls.save(new AiCall(request.flow(), request.model(), usage,
                price(request.model(), billedInput, usage.output()), response.stopReason()));
    }

    private BigDecimal price(String model, long inputTokens, long outputTokens) {
        if (properties.isLocal()) {
            return BigDecimal.ZERO;
        }
        var price = properties.price(model);
        return price.input().multiply(BigDecimal.valueOf(inputTokens))
                .add(price.output().multiply(BigDecimal.valueOf(outputTokens)))
                .divide(MILLION, 6, RoundingMode.UP);
    }

    private AppSetting setting() {
        return settings.findById(MONTHLY_CAP_KEY)
                .orElseThrow(() -> new IllegalStateException("Missing setting " + MONTHLY_CAP_KEY));
    }
}
