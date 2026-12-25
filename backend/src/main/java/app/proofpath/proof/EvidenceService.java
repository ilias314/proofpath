package app.proofpath.proof;

import app.proofpath.readiness.SkillLevel;
import java.util.Map;
import java.util.UUID;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EvidenceService {

    private static final String USER = "user";

    private final SkillEvidenceRepository evidence;

    EvidenceService(SkillEvidenceRepository evidence) {
        this.evidence = evidence;
    }

    /** The level is derived from evidence rather than stored, so it cannot drift. */
    @Transactional(readOnly = true)
    public Map<UUID, SkillLevel> currentLevels() {
        return evidence.findByRevokedAtIsNull().stream().collect(Collectors.toMap(
                SkillEvidence::skillId, SkillEvidence::level,
                BinaryOperator.maxBy(Enum<SkillLevel>::compareTo)));
    }

    /** Replaces the user's own statement; null removes it. History is kept. */
    @Transactional
    public void setUserLevel(UUID skillId, SkillLevel level) {
        evidence.findBySkillIdAndSourceAndRevokedAtIsNull(skillId, USER).forEach(SkillEvidence::revoke);
        if (level != null) {
            evidence.save(new SkillEvidence(skillId, level, USER));
        }
    }
}
