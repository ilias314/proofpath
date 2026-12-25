package app.proofpath.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "skill")
class Skill {

    @Id
    private UUID id;
    private String slug;
    private String name;
    private String category;
    @Enumerated(EnumType.STRING)
    private SkillSource source;
    private boolean active;

    protected Skill() {
    }

    Skill(String slug, String name, String category, SkillSource source) {
        this.id = UUID.randomUUID();
        this.slug = slug;
        this.source = source;
        update(name, category);
    }

    void update(String name, String category) {
        this.name = name;
        this.category = category;
        this.active = true;
    }

    void deactivate() {
        this.active = false;
    }

    UUID id() {
        return id;
    }

    String slug() {
        return slug;
    }

    String name() {
        return name;
    }

    String category() {
        return category;
    }

    SkillSource source() {
        return source;
    }

    boolean active() {
        return active;
    }
}
