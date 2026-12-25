package app.proofpath.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai/budget")
class BudgetController {

    record BudgetResponse(BigDecimal monthlyCapUsd, BigDecimal spentThisMonthUsd, String provider,
            String model, boolean ready) {
    }

    record CapRequest(
            @NotNull @DecimalMin("0") @DecimalMax("1000") @Digits(integer = 4, fraction = 2) BigDecimal monthlyCapUsd) {
    }

    private final BudgetService budget;
    private final AiProperties properties;

    BudgetController(BudgetService budget, AiProperties properties) {
        this.budget = budget;
        this.properties = properties;
    }

    @GetMapping
    BudgetResponse get() {
        return new BudgetResponse(budget.monthlyCapUsd(), budget.spentThisMonthUsd(),
                properties.provider().name().toLowerCase(java.util.Locale.ROOT), properties.model(),
                properties.isReady());
    }

    @PutMapping
    BudgetResponse change(@Valid @RequestBody CapRequest body) {
        budget.changeCap(body.monthlyCapUsd());
        return get();
    }
}
