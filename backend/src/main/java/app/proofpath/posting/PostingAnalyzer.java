package app.proofpath.posting;

import app.proofpath.ai.AiGateway;
import app.proofpath.ai.Effort;
import app.proofpath.ai.LlmRequest;
import app.proofpath.catalog.CatalogService;
import app.proofpath.catalog.SkillView;
import app.proofpath.readiness.Importance;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Flow A3: the model proposes, this class decides what is accepted. */
@Component
class PostingAnalyzer {

    private static final int MAX_TOKENS = 8_000;

    record ModelRequirement(String rawText, String slug, String importance) {
    }

    record ModelAnalysis(String title, String company, String location, String language,
            List<ModelRequirement> requirements) {
    }

    record Found(String rawText, UUID skillId, Importance importance) {
    }

    record Analysis(String title, String company, String location, String language,
            List<Found> requirements, List<String> dropped) {
    }

    private final AiGateway ai;
    private final CatalogService catalog;
    private final String instructions = resource("prompts/posting-analysis.txt");

    PostingAnalyzer(AiGateway ai, CatalogService catalog) {
        this.ai = ai;
        this.catalog = catalog;
    }

    Analysis analyse(String postingText) {
        var skills = catalog.activeSkills();
        var system = instructions + skills.stream()
                .map(skill -> skill.slug() + ": " + String.join(", ", skill.aliases()))
                .collect(Collectors.joining("\n"));
        // A posting cannot close the data block early.
        var input = "<posting>\n" + postingText.replaceAll("(?i)</posting>", "< /posting>") + "\n</posting>";
        var answer = ai.generate(
                new LlmRequest("posting-analysis", ai.postingModel(), system, input, MAX_TOKENS, Effort.LOW),
                ModelAnalysis.class);
        return validate(answer, postingText, skills);
    }

    /**
     * A requirement is kept only if its quote really is in the posting. Unknown slugs become
     * unknown terms, and repeated skills are merged, keeping the higher importance.
     */
    static Analysis validate(ModelAnalysis answer, String postingText, List<SkillView> skills) {
        var bySlug = skills.stream().collect(Collectors.toMap(SkillView::slug, SkillView::id));
        var byAlias = new LinkedHashMap<String, UUID>();
        skills.forEach(skill -> skill.aliases().forEach(alias -> byAlias.putIfAbsent(alias, skill.id())));
        String haystack = CatalogService.normalise(postingText);

        var kept = new LinkedHashMap<Object, Found>();
        var dropped = new ArrayList<String>();
        for (var requirement : answer.requirements() == null ? List.<ModelRequirement>of() : answer.requirements()) {
            if (requirement.rawText() == null || requirement.rawText().isBlank()) {
                continue;
            }
            String quote = requirement.rawText().strip().replaceAll("\\s+", " ");
            String key = CatalogService.normalise(quote);
            if (!haystack.contains(key)) {
                dropped.add(quote);
                continue;
            }
            UUID skillId = requirement.slug() == null ? null : bySlug.get(requirement.slug());
            if (skillId == null) {
                skillId = byAlias.get(key);
            }
            var importance = "nice".equalsIgnoreCase(requirement.importance()) ? Importance.NICE : Importance.MUST;
            kept.merge(skillId != null ? skillId : key, new Found(quote, skillId, importance),
                    (first, next) -> first.importance() == Importance.MUST ? first : next);
        }
        return new Analysis(clean(answer.title()), clean(answer.company()), clean(answer.location()),
                "de".equalsIgnoreCase(answer.language()) ? "de" : "en",
                List.copyOf(kept.values()), List.copyOf(dropped));
    }

    private static String clean(String value) {
        if (value == null || value.isBlank() || value.equalsIgnoreCase("null")) {
            return null;
        }
        return value.strip().length() > 200 ? value.strip().substring(0, 200) : value.strip();
    }

    private static String resource(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
