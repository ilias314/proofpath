package app.proofpath.proof;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

interface SkillEvidenceRepository extends JpaRepository<SkillEvidence, UUID> {

    List<SkillEvidence> findByRevokedAtIsNull();

    List<SkillEvidence> findBySkillIdAndSourceAndRevokedAtIsNull(UUID skillId, String source);
}
