package app.proofpath.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalog/skills")
class SkillController {

    record NewSkill(@NotBlank String name) {
    }

    record Created(String slug, String name) {
    }

    private final CatalogService catalog;

    SkillController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Created add(@Valid @RequestBody NewSkill body) {
        var skill = catalog.addUserSkill(body.name(), "Other");
        return new Created(skill.slug(), skill.name());
    }
}
