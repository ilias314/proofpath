package app.proofpath.readiness;

import static app.proofpath.readiness.Importance.MUST;
import static app.proofpath.readiness.Importance.NICE;
import static app.proofpath.readiness.SkillLevel.CLAIMED;
import static app.proofpath.readiness.SkillLevel.DEMONSTRATED;
import static app.proofpath.readiness.SkillLevel.TESTED;
import static org.assertj.core.api.Assertions.assertThat;

import app.proofpath.readiness.ReadinessCalculator.Item;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReadinessCalculatorTest {

    @Test
    void mustHavesWeighTwiceAsMuchAsNiceToHaves() {
        var result = ReadinessCalculator.calculate(List.of(
                new Item(MUST, true, TESTED), new Item(MUST, true, null), new Item(NICE, true, DEMONSTRATED)));

        assertThat(result.score()).isEqualTo(60); // (2 + 1) / (2 + 2 + 1)
        assertThat(result.mustMet()).isEqualTo(1);
        assertThat(result.mustTotal()).isEqualTo(2);
        assertThat(result.demonstrated()).isEqualTo(1);
    }

    @Test
    void aClaimDoesNotCount() {
        var result = ReadinessCalculator.calculate(List.of(new Item(MUST, true, CLAIMED)));

        assertThat(result.score()).isZero();
        assertThat(result.mustMet()).isZero();
    }

    @Test
    void unmappedRequirementsAreCountedButNotScored() {
        var result = ReadinessCalculator.calculate(List.of(
                new Item(MUST, true, TESTED), new Item(MUST, false, null)));

        assertThat(result.score()).isEqualTo(100);
        assertThat(result.unmapped()).isEqualTo(1);
    }

    @Test
    void thereIsNoScoreWithoutMappedRequirements() {
        assertThat(ReadinessCalculator.calculate(List.of()).score()).isNull();
        assertThat(ReadinessCalculator.calculate(List.of(new Item(NICE, false, null))).score()).isNull();
    }

    @Test
    void roundsToTheNearestPoint() {
        var result = ReadinessCalculator.calculate(List.of(
                new Item(NICE, true, TESTED), new Item(NICE, true, TESTED), new Item(NICE, true, null)));

        assertThat(result.score()).isEqualTo(67);
    }
}
