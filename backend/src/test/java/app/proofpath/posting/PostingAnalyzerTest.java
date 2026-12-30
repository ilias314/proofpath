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
        var result = validate(new ModelRequirement("Kubernetes", null, "must", null));

        assertThat(result.requirements()).isEmpty();
        assertThat(result.dropped()).containsExactly("Kubernetes");
    }

    @Test
    void mergesOneSkillAndKeepsTheHigherImportance() {
        var result = validate(
                new ModelRequirement("Java 21", "java", "nice", null), new ModelRequirement("Java", "java", "must", null));

        assertThat(result.requirements()).singleElement()
                .satisfies(found -> assertThat(found.importance()).isEqualTo(MUST));
    }

    @Test
    void treatsAnInventedSlugAsAnUnknownTerm() {
        var result = validate(new ModelRequirement("COBOL", "cobol", "must", null));

        assertThat(result.requirements()).singleElement()
                .satisfies(found -> assertThat(found.skillId()).isNull());
    }

    @Test
    void mapsAKnownAliasTheModelMissed() {
        var result = validate(new ModelRequirement("Docker", null, "nice", null));

        assertThat(result.requirements()).singleElement().satisfies(found -> {
            assertThat(found.skillId()).isEqualTo(DOCKER.id());
            assertThat(found.importance()).isEqualTo(NICE);
        });
    }

    @Test
    void proposesANewSkillOnlyForAShortTechnicalName() {
        assertThat(validate(new ModelRequirement("COBOL", null, "must", "languages")).requirements())
                .singleElement()
                .satisfies(found -> assertThat(found.newCategory()).isEqualTo("Languages"));
        assertThat(validate(new ModelRequirement("COBOL", null, "must", null)).requirements())
                .singleElement()
                .satisfies(found -> assertThat(found.newCategory()).isEqualTo("Other"));
    }

    @Test
    void findsEveryKnownSkillNamedInALongerQuote() {
        assertThat(validate(new ModelRequirement("Docker von Vorteil. Java ist Pflicht.", null, "must", "Tools"))
                .requirements()).extracting(PostingAnalyzer.Found::skillId)
                .containsExactlyInAnyOrder(JAVA.id(), DOCKER.id());
    }

    @Test
    void leavesOutLanguagesAndSoftSkills() {
        var text = "Gute Deutschkenntnisse, Teamfähigkeit und moderne Cloud-Konzepte.";
        var result = PostingAnalyzer.validate(new ModelAnalysis(null, null, null, "de", List.of(
                new ModelRequirement("Deutschkenntnisse", null, "must", "Other"),
                new ModelRequirement("Teamfähigkeit", null, "must", "Other"),
                new ModelRequirement("moderne Cloud-Konzepte", null, "must", "Tools"))), text, List.of(JAVA));

        assertThat(result.requirements()).singleElement()
                .satisfies(found -> assertThat(found.newCategory()).isNull());
    }

    @Test
    void leavesOutDegreeSubjects() {
        var text = "Studium der Informatik oder Elektrotechnik.";
        var result = PostingAnalyzer.validate(new ModelAnalysis(null, null, null, "de", List.of(
                new ModelRequirement("Informatik", null, "must", "Other"),
                new ModelRequirement("Elektrotechnik", null, "must", "Other"))), text, List.of(JAVA));

        assertThat(result.requirements()).isEmpty();
    }

    @Test
    void findsAPlainlyNamedSkillTheModelSkipped() {
        var result = PostingAnalyzer.addNamed(
                validate(new ModelRequirement("Java", "java", "nice", null)), TEXT, List.of(JAVA, DOCKER));

        assertThat(result.requirements()).extracting(PostingAnalyzer.Found::skillId)
                .containsExactly(JAVA.id(), DOCKER.id());
        assertThat(result.requirements().getFirst().importance()).isEqualTo(NICE);
    }

    @Test
    void leavesOutTheJobTitle() {
        assertThat(validate(new ModelRequirement("Werkstudent", null, "must", "Other")).requirements()).isEmpty();
    }

    @Test
    void turnsTheWordNullIntoNoValue() {
        assertThat(validate().location()).isNull();
    }
}
