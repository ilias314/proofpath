package app.proofpath.catalog;

import app.proofpath.common.ApiException;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {

    /** Longer phrases are sentences, not names, and must not become aliases. */
    private static final int MAX_ALIAS_LENGTH = 40;

    private final SkillRepository skills;
    private final SkillAliasRepository aliases;

    CatalogService(SkillRepository skills, SkillAliasRepository aliases) {
        this.skills = skills;
        this.aliases = aliases;
    }

    public static String normalise(String text) {
        return text.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    @Transactional(readOnly = true)
    public List<SkillView> activeSkills() {
        var bySkill = aliases.findAll().stream().collect(Collectors.groupingBy(
                SkillAlias::skillId, Collectors.mapping(SkillAlias::alias, Collectors.toList())));
        return skills.findAll().stream()
                .filter(Skill::active)
                .sorted(Comparator.comparing(Skill::category).thenComparing(Skill::name))
                .map(skill -> view(skill, bySkill.getOrDefault(skill.id(), List.of())))
                .toList();
    }

    /** Includes inactive skills, so old requirements keep their names. */
    @Transactional(readOnly = true)
    public Map<UUID, SkillView> byId() {
        return skills.findAll().stream()
                .map(skill -> view(skill, List.of()))
                .collect(Collectors.toMap(SkillView::id, Function.identity()));
    }

    @Transactional(readOnly = true)
    public SkillView require(String slug) {
        return activeSkills().stream()
                .filter(skill -> skill.slug().equals(slug))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Skill " + slug));
    }

    /** Remembers how a posting named a skill, so the next posting maps it without help. */
    @Transactional
    public void learnAlias(UUID skillId, String phrase) {
        String alias = normalise(phrase);
        if (!alias.isEmpty() && alias.length() <= MAX_ALIAS_LENGTH && !aliases.existsByAlias(alias)) {
            aliases.save(new SkillAlias(skillId, alias, SkillSource.user));
        }
    }

    /** A skill found in a posting. A name the catalog already knows returns that skill. */
    @Transactional
    public UUID findOrAdd(String name, String category) {
        return aliases.findAll().stream()
                .filter(known -> known.alias().equals(normalise(name)))
                .map(SkillAlias::skillId)
                .findFirst()
                .orElseGet(() -> addUserSkill(name, category).id());
    }

    /** Adds a skill the catalog does not have yet. */
    @Transactional
    public SkillView addUserSkill(String name, String category) {
        String clean = name.strip();
        String alias = normalise(clean);
        if (alias.isEmpty() || alias.length() > MAX_ALIAS_LENGTH) {
            throw ApiException.invalid("A skill name needs 1 to " + MAX_ALIAS_LENGTH + " characters.");
        }
        if (aliases.existsByAlias(alias)) {
            throw ApiException.invalid("A skill already answers to \"" + clean + "\".");
        }
        // The random suffix keeps names like "C#" and "C++" from colliding on one slug.
        String base = Normalizer.normalize(alias, Normalizer.Form.NFD)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        var skill = skills.save(new Skill(
                "user-" + base + "-" + UUID.randomUUID().toString().substring(0, 8),
                clean, category, SkillSource.user));
        aliases.save(new SkillAlias(skill.id(), alias, SkillSource.user));
        return view(skill, List.of(alias));
    }

    private static SkillView view(Skill skill, List<String> aliases) {
        return new SkillView(skill.id(), skill.slug(), skill.name(), skill.category(), aliases);
    }
}
