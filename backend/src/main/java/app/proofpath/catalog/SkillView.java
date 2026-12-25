package app.proofpath.catalog;

import java.util.List;
import java.util.UUID;

/** What other modules see of a skill. Aliases are lower case and include the name. */
public record SkillView(UUID id, String slug, String name, String category, List<String> aliases) {
}
