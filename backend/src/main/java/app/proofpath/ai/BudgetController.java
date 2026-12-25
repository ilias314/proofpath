package app.proofpath.ai;

import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai/budget")
class BudgetController {

    private final BudgetService budget;

    BudgetController(BudgetService budget) {
        this.budget = budget;
    }

    @GetMapping
    BudgetResponse get() {
        return new BudgetResponse(budget.monthlyCapUsd());
    }

    record BudgetResponse(BigDecimal monthlyCapUsd) {
    }
}
