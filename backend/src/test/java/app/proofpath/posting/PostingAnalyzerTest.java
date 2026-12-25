package app.proofpath.posting;

import static app.proofpath.readiness.Importance.MUST;
import static app.proofpath.readiness.Importance.NICE;
import static org.assertj.core.api.Assertions.assertThat;

import app.proofpath.catalog.SkillView;
import app.proofpath.posting.PostingAnalyzer.ModelAnalysis;
import app.proofpath.posting.PostingAnalyzer.ModelRequirement;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PostingAnalyzerTest {

    private static final SkillView JAVA =
            new SkillView(UUID.randomUUID(), "java", "Java", "Languages", List.of("java", "java 21"));
    private static final SkillView DOCKER =
            new SkillView(UUID.randomUUID(), "docker", "Docker", "DevOps", List.of("docker"));
    private static final String TEXT = "Werkstudent: Java 21,\n  Docker von Vorteil. Java ist Pflicht. COBOL.";

    private static PostingAnalyzer.Analysis validate(ModelRequirement... requirements) {
        return PostingAnalyzer.validate(new ModelAnalysis("Werkstudent", null, "null", "de", List.of(requirements)),
                TEXT, List.of(JAVA, DOCKER));
    }

    @Test
    void dropsQuotesThatAreNotInThePosting() {
        var result = validate(new ModelRequirement("Kubernetes", null, "must"));

        assertThat(result.requirements()).isEmpty();
        assertThat(result.dropped()).containsExactly("Kubernetes");
    }

    @Test
    void mergesOneSkillAndKeepsTheHigherImportance() {
        var result = validate(
                new ModelRequirement("Java 21", "java", "nice"), new ModelRequirement("Java", "java", "must"));

        assertThat(result.requirements()).singleElement()
                .satisfies(found -> assertThat(found.importance()).isEqualTo(MUST));
    }

    @Test
    void treatsAnInventedSlugAsAnUnknownTerm() {
        var result = validate(new ModelRequirement("COBOL", "cobol", "must"));

        assertThat(result.requirements()).singleElement()
                .satisfies(found -> assertThat(found.skillId()).isNull());
    }

    @Test
    void mapsAKnownAliasTheModelMissed() {
        var result = validate(new ModelRequirement("Docker", null, "nice"));

        assertThat(result.requirements()).singleElement().satisfies(found -> {
            assertThat(found.skillId()).isEqualTo(DOCKER.id());
            assertThat(found.importance()).isEqualTo(NICE);
        });
    }

    @Test
    void turnsTheWordNullIntoNoValue() {
        assertThat(validate().location()).isNull();
    }
}
