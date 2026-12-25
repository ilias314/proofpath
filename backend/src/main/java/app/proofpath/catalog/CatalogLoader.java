package app.proofpath.catalog;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * Copies the reviewed YAML catalog into the database on every start. Skills and aliases
 * the user added are kept; skills removed from the file are only deactivated.
 */
@Component
class CatalogLoader implements ApplicationRunner {

    record Entry(String slug, String name, String category, List<String> aliases) {
    }

    private final SkillRepository skills;
    private final SkillAliasRepository aliases;

    CatalogLoader(SkillRepository skills, SkillAliasRepository aliases) {
        this.skills = skills;
        this.aliases = aliases;
    }

    static List<Entry> read() {
        try (InputStream in = new ClassPathResource("catalog/skills.yaml").getInputStream()) {
            List<Map<String, Object>> raw = new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
            return raw.stream().map(map -> {
                var all = new LinkedHashSet<String>();
                all.add(CatalogService.normalise((String) map.get("name")));
                ((List<?>) map.getOrDefault("aliases", List.of()))
                        .forEach(alias -> all.add(CatalogService.normalise(alias.toString())));
                return new Entry((String) map.get("slug"), (String) map.get("name"),
                        (String) map.get("category"), List.copyOf(all));
            }).toList();
        } catch (IOException exception) {
            throw new IllegalStateException("The skill catalog cannot be read", exception);
        }
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        var entries = read();
        aliases.deleteCatalogAliases();
        var existing = skills.findAll().stream().collect(Collectors.toMap(Skill::slug, skill -> skill));
        var taken = new HashSet<String>();
        aliases.findAll().forEach(alias -> taken.add(alias.alias()));
        var seen = new HashMap<String, Skill>();
        for (Entry entry : entries) {
            Skill skill = existing.get(entry.slug());
            if (skill == null) {
                skill = skills.save(new Skill(entry.slug(), entry.name(), entry.category(), SkillSource.catalog));
            } else {
                skill.update(entry.name(), entry.category());
            }
            seen.put(entry.slug(), skill);
            for (String alias : entry.aliases()) {
                if (taken.add(alias)) {
                    aliases.save(new SkillAlias(skill.id(), alias, SkillSource.catalog));
                }
            }
        }
        existing.values().stream()
                .filter(skill -> skill.source() == SkillSource.catalog && !seen.containsKey(skill.slug()))
                .forEach(Skill::deactivate);
    }
}
