package app.proofpath.ai;

import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BudgetService {

    static final String MONTHLY_CAP_KEY = "ai.monthly_cap_usd";

    private final AppSettingRepository settings;

    BudgetService(AppSettingRepository settings) {
        this.settings = settings;
    }

    @Transactional(readOnly = true)
    public BigDecimal monthlyCapUsd() {
        return settings.findById(MONTHLY_CAP_KEY)
                .map(setting -> new BigDecimal(setting.value()))
                .orElseThrow(() -> new IllegalStateException("Missing setting " + MONTHLY_CAP_KEY));
    }
}
