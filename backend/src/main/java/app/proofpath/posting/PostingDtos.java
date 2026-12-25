package app.proofpath.posting;

import app.proofpath.readiness.Importance;
import app.proofpath.readiness.Readiness;
import app.proofpath.readiness.SkillLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

final class PostingDtos {

    private PostingDtos() {
    }

    record NewPosting(@NotBlank @Size(min = 50, max = 20_000) String text) {
    }

    record PostingUpdate(@Size(max = 200) String title, @Size(max = 200) String company,
            @NotNull PostingStatus status) {
    }

    record NewRequirement(@NotBlank @Size(max = 200) String rawText, String skillSlug,
            @NotNull Importance importance) {
    }

    /** Fields left null are not changed. */
    record RequirementUpdate(String skillSlug, Importance importance, Boolean ignored) {
    }

    record Summary(UUID id, String title, String company, String location, PostingStatus status,
            Instant foundAt, boolean analysed, Readiness readiness) {
    }

    record RequirementResponse(UUID id, String rawText, String skillSlug, String skillName,
            Importance importance, MappingStatus status, SkillLevel level) {
    }

    record Detail(Summary summary, String language, String text, List<RequirementResponse> requirements,
            List<String> droppedTerms) {
    }

    record Gap(String skillSlug, String skillName, SkillLevel level, int postings, int weight) {
    }

    record Target(UUID id, String title, String company, Readiness readiness) {
    }

    record Gaps(List<Target> targets, List<Gap> skills) {
    }
}
