package app.proofpath.posting;

import app.proofpath.ai.AiGateway;
import app.proofpath.ai.Effort;
import app.proofpath.ai.LlmRequest;
import app.proofpath.catalog.CatalogService;
import app.proofpath.catalog.SkillView;
import app.proofpath.common.ApiException;
import app.proofpath.readiness.Importance;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Flow A3: the model proposes, this class decides what is accepted. */
@Component
class PostingAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(PostingAnalyzer.class);
    private static final int MAX_TOKENS = 8_000;
    private static final int MAX_NAME_LENGTH = 40;
    private static final int MAX_NAME_WORDS = 4;
    /** Shorter aliases, such as "go" or "r", are ordinary words inside a sentence. */
    private static final int MIN_INNER_ALIAS = 3;
    /** Spoken languages and soft skills, which the model is told to leave out and sometimes does not. */
    private static final Pattern LEFT_OUT = Pattern.compile(
            "^(deutsch|englisch|german|english)\\b|deutschkenntnis|englischkenntnis|sprachkenntnis|teamfähig|teamwork|kommunikation|communication"
                    + "|orientierung|arbeitsweise|motivation"
                    // Degree subjects, which name what someone studied and not a skill.
                    + "|^(wirtschafts)?informatik$|^(elektrotechnik|mechatronik|maschinenbau)$");
    /** Words that show a phrase describes people or duties, so it must not become a skill. */
    private static final Pattern NOT_A_SKILL = Pattern.compile(
            "teams\\b|bereich|provider|dienstleister|anforderung|vorgabe|kenntnis|erfahrung");
    /** Categories a new skill may open, besides those the catalog already uses. */
    private static final List<String> EXTRA_CATEGORIES = List.of("Security", "Tools", "Other");

    record ModelRequirement(String rawText, String slug, String importance, String category) {
    }

    record ModelAnalysis(String title, String company, String location, String language,
            List<ModelRequirement> requirements) {
    }

    /** {@code newCategory} is set when the term may become a new skill. */
    record Found(String rawText, UUID skillId, Importance importance, String newCategory) {
    }

    record SortedTerm(String phrase, String category) {
    }

    record Sorting(List<SortedTerm> items) {
    }

    record Analysis(String title, String company, String location, String language,
            List<Found> requirements, List<String> dropped) {
    }

    private final AiGateway ai;
    private final CatalogService catalog;
    private final String instructions = resource("prompts/posting-analysis.txt");
    private final String sorting = resource("prompts/skill-sorting.txt");

    PostingAnalyzer(AiGateway ai, CatalogService catalog) {
        this.ai = ai;
        this.catalog = catalog;
    }

    Analysis analyse(String postingText) {
        var skills = catalog.activeSkills();
        var system = instructions.replace("{categories}", String.join(", ", categories(skills))) + skills.stream()
                // Skills added from postings are matched by name only: offered here, the model picks them at random.
                .filter(skill -> !skill.slug().startsWith("user-"))
                .map(skill -> skill.slug() + ": " + String.join(", ", skill.aliases()))
                .collect(Collectors.joining("\n"));
        // A posting cannot close the data block early.
        var input = "<posting>\n" + postingText.replaceAll("(?i)</posting>", "< /posting>") + "\n</posting>";
        var answer = ai.generate(
                new LlmRequest("posting-analysis", ai.postingModel(), system, input, MAX_TOKENS, Effort.LOW),
                ModelAnalysis.class);
        return sorted(addNamed(validate(answer, postingText, skills), postingText, skills), categories(skills));
    }

    /**
     * The extraction also picks up perks and duties. A second, narrower question decides which
     * unknown terms are skills. If it fails, the analysis stands and nothing is added.
     */
    private Analysis sorted(Analysis analysis, List<String> categories) {
        var terms = analysis.requirements().stream()
                .filter(found -> found.newCategory() != null)
                .map(Found::rawText)
                .toList();
        if (terms.isEmpty()) {
            return analysis;
        }
        var verdicts = new HashMap<String, String>();
        try {
            var answer = ai.generate(new LlmRequest("skill-sorting", ai.postingModel(),
                    sorting + String.join(", ", categories), String.join("\n", terms), MAX_TOKENS, Effort.LOW),
                    Sorting.class);
            for (var item : answer.items() == null ? List.<SortedTerm>of() : answer.items()) {
                categories.stream()
                        .filter(known -> known.equalsIgnoreCase(item.category()))
                        .findFirst()
                        .ifPresent(known -> verdicts.put(CatalogService.normalise(String.valueOf(item.phrase())), known));
            }
        } catch (ApiException exception) {
            log.warn("New skills were not sorted: {}", exception.getMessage());
        }
        var requirements = analysis.requirements().stream()
                .map(found -> found.newCategory() == null ? found : new Found(found.rawText(), found.skillId(),
                        found.importance(), verdicts.get(CatalogService.normalise(found.rawText()))))
                .toList();
        return new Analysis(analysis.title(), analysis.company(), analysis.location(), analysis.language(),
                requirements, analysis.dropped());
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

        var categories = categories(skills);
        String title = clean(answer.title());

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
            if (isJobTitle(key, title) || LEFT_OUT.matcher(key).find()) {
                continue;
            }
            UUID skillId = requirement.slug() == null ? null : bySlug.get(requirement.slug());
            if (skillId == null) {
                skillId = byAlias.get(key);
            }
            var importance = "nice".equalsIgnoreCase(requirement.importance()) ? Importance.NICE : Importance.MUST;
            // A line such as "AWS, Azure oder Google Cloud" names several skills.
            var inside = namedInside(quote, key, skills);
            inside.forEach((id, name) -> keep(kept, id, new Found(name, id, importance, null)));
            // Skills the quote names outrank a match the model guessed for the whole line.
            if (!inside.isEmpty() && !inside.containsKey(skillId)) {
                continue;
            }
            String newCategory = skillId != null || !looksLikeAName(quote, key)
                    ? null
                            : categories.stream()
                                    .filter(known -> known.equalsIgnoreCase(requirement.category()))
                                    .findFirst()
                                    .orElse("Other");
            keep(kept, skillId != null ? skillId : key, new Found(quote, skillId, importance, newCategory));
        }
        return new Analysis(title, clean(answer.company()), clean(answer.location()),
                "de".equalsIgnoreCase(answer.language()) ? "de" : "en",
                List.copyOf(kept.values()), List.copyOf(dropped));
    }

    /**
     * The model skips skills that are written out plainly, mostly in task lists, so every name the
     * catalog knows is also searched for in the whole posting. What the model found comes first.
     */
    static Analysis addNamed(Analysis analysis, String postingText, List<SkillView> skills) {
        String text = postingText.strip().replaceAll("\\s+", " ");
        var known = analysis.requirements().stream().map(Found::skillId).collect(Collectors.toSet());
        var requirements = new ArrayList<>(analysis.requirements());
        namedInside(text, CatalogService.normalise(text), skills).forEach((id, name) -> {
            if (!known.contains(id)) {
                requirements.add(new Found(name, id, Importance.MUST, null));
            }
        });
        return new Analysis(analysis.title(), analysis.company(), analysis.location(), analysis.language(),
                List.copyOf(requirements), analysis.dropped());
    }

    private static void keep(Map<Object, Found> kept, Object id, Found found) {
        kept.merge(id, found, (first, next) -> first.importance() == Importance.MUST ? first : next);
    }

    /**
     * Known skills named within a quote, each with the words the posting used. Longer names go
     * first, so "Spring Boot" is not also read as "Spring".
     */
    private static Map<UUID, String> namedInside(String quote, String key, List<SkillView> skills) {
        var names = skills.stream()
                .flatMap(skill -> skill.aliases().stream()
                        .filter(alias -> alias.length() >= MIN_INNER_ALIAS)
                        .map(alias -> Map.entry(alias, skill.id())))
                .sorted(Comparator.comparingInt((Map.Entry<String, UUID> name) -> name.getKey().length()).reversed())
                .toList();
        var named = new LinkedHashMap<UUID, String>();
        var used = new BitSet();
        for (var name : names) {
            var match = Pattern
                    .compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(name.getKey()) + "(?![\\p{L}\\p{N}+#])")
                    .matcher(key);
            while (match.find()) {
                int taken = used.nextSetBit(match.start());
                if (taken < 0 || taken >= match.end()) {
                    used.set(match.start(), match.end());
                    named.putIfAbsent(name.getValue(), quote.substring(match.start(), match.end()));
                }
            }
        }
        return named;
    }

    /** Only a short name is safe to turn into a skill: "moderne Cloud-Konzepte" is a description. */
    private static boolean looksLikeAName(String quote, String key) {
        var words = quote.split(" ");
        return quote.length() <= MAX_NAME_LENGTH && words.length <= MAX_NAME_WORDS
                && !quote.equals(quote.toLowerCase(Locale.ROOT))
                && !(words.length > 1 && Character.isLowerCase(quote.charAt(0)))
                && !NOT_A_SKILL.matcher(key).find();
    }

    private static List<String> categories(List<SkillView> skills) {
        return Stream.concat(skills.stream().map(SkillView::category), EXTRA_CATEGORIES.stream())
                .filter(category -> !category.equals("Added by you"))
                .distinct()
                .toList();
    }

    private static boolean isJobTitle(String quote, String title) {
        return quote.contains("(m/w") || (title != null
                && quote.equals(CatalogService.normalise(title.replaceAll("\\(.*?\\)", ""))));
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
