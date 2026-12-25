package app.proofpath.proof;

import app.proofpath.catalog.CatalogService;
import app.proofpath.readiness.SkillLevel;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/skills")
class SkillLevelController {

    record SkillResponse(String slug, String name, String category, SkillLevel level) {
    }

    record LevelRequest(SkillLevel level) {
    }

    private final CatalogService catalog;
    private final EvidenceService evidence;

    SkillLevelController(CatalogService catalog, EvidenceService evidence) {
        this.catalog = catalog;
        this.evidence = evidence;
    }

    @GetMapping
    List<SkillResponse> list() {
        var levels = evidence.currentLevels();
        return catalog.activeSkills().stream()
                .map(skill -> new SkillResponse(
                        skill.slug(), skill.name(), skill.category(), levels.get(skill.id())))
                .toList();
    }

    @PutMapping("/{slug}/level")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void setLevel(@PathVariable String slug, @RequestBody LevelRequest body) {
        evidence.setUserLevel(catalog.require(slug).id(), body.level());
    }
}
