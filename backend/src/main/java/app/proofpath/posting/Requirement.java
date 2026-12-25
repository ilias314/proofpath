package app.proofpath.posting;

import app.proofpath.readiness.Importance;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "requirement")
class Requirement {

    @Id
    private UUID id;
    @Column(name = "raw_text")
    private String rawText;
    @Column(name = "skill_id")
    private UUID skillId;
    @Enumerated(EnumType.STRING)
    private Importance importance;
    @Enumerated(EnumType.STRING)
    @Column(name = "mapping_status")
    private MappingStatus status;
    @Column(name = "edited_by_user")
    private boolean editedByUser;

    protected Requirement() {
    }

    Requirement(String rawText, UUID skillId, Importance importance, boolean editedByUser) {
        this.id = UUID.randomUUID();
        this.rawText = rawText;
        this.skillId = skillId;
        this.importance = importance;
        this.status = skillId == null ? MappingStatus.UNKNOWN : MappingStatus.MAPPED;
        this.editedByUser = editedByUser;
    }

    void mapTo(UUID skillId) {
        this.skillId = skillId;
        this.status = MappingStatus.MAPPED;
        this.editedByUser = true;
    }

    void ignore() {
        this.status = MappingStatus.IGNORED;
        this.editedByUser = true;
    }

    void restore() {
        this.status = skillId == null ? MappingStatus.UNKNOWN : MappingStatus.MAPPED;
        this.editedByUser = true;
    }

    void weigh(Importance importance) {
        this.importance = importance;
        this.editedByUser = true;
    }

    UUID id() {
        return id;
    }

    String rawText() {
        return rawText;
    }

    UUID skillId() {
        return skillId;
    }

    Importance importance() {
        return importance;
    }

    boolean editedByUser() {
        return editedByUser;
    }

    MappingStatus status() {
        return status;
    }
}
