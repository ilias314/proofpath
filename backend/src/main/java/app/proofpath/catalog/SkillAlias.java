package app.proofpath.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "skill_alias")
class SkillAlias {

    @Id
    private UUID id;
    @Column(name = "skill_id")
    private UUID skillId;
    private String alias;
    @Enumerated(EnumType.STRING)
    private SkillSource source;

    protected SkillAlias() {
    }

    SkillAlias(UUID skillId, String alias, SkillSource source) {
        this.id = UUID.randomUUID();
        this.skillId = skillId;
        this.alias = alias;
        this.source = source;
    }

    UUID skillId() {
        return skillId;
    }

    String alias() {
        return alias;
    }
}
