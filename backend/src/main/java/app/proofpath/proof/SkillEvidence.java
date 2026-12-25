package app.proofpath.proof;

import app.proofpath.readiness.SkillLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "skill_evidence")
class SkillEvidence {

    @Id
    private UUID id;
    @Column(name = "skill_id")
    private UUID skillId;
    @Enumerated(EnumType.STRING)
    private SkillLevel level;
    private String source;
    @Column(name = "created_at")
    private Instant createdAt;
    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected SkillEvidence() {
    }

    SkillEvidence(UUID skillId, SkillLevel level, String source) {
        this.id = UUID.randomUUID();
        this.skillId = skillId;
        this.level = level;
        this.source = source;
        this.createdAt = Instant.now();
    }

    void revoke() {
        this.revokedAt = Instant.now();
    }

    UUID skillId() {
        return skillId;
    }

    SkillLevel level() {
        return level;
    }
}
