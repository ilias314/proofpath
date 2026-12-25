package app.proofpath.posting;

import app.proofpath.catalog.CatalogService;
import app.proofpath.catalog.SkillView;
import app.proofpath.proof.EvidenceService;
import app.proofpath.readiness.Readiness;
import app.proofpath.readiness.ReadinessCalculator;
import app.proofpath.readiness.SkillLevel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read side: postings with their readiness, and the gaps across target postings. */
@Service
class PostingViews {

    private final PostingRepository postings;
    private final CatalogService catalog;
    private final EvidenceService evidence;

    PostingViews(PostingRepository postings, CatalogService catalog, EvidenceService evidence) {
        this.postings = postings;
        this.catalog = catalog;
        this.evidence = evidence;
    }

    @Transactional(readOnly = true)
    public List<PostingDtos.Summary> list() {
        var levels = evidence.currentLevels();
        return postings.findAllByOrderByFoundAtDesc().stream()
                .map(posting -> summary(posting, levels))
                .toList();
    }

    @Transactional(readOnly = true)
    public PostingDtos.Detail detail(UUID id) {
        var posting = postings.findById(id)
                .orElseThrow(() -> app.proofpath.common.ApiException.notFound("The posting"));
        var levels = evidence.currentLevels();
        var skills = catalog.byId();
        var requirements = posting.requirements().stream()
                .map(requirement -> {
                    SkillView skill = skills.get(requirement.skillId());
                    return new PostingDtos.RequirementResponse(requirement.id(), requirement.rawText(),
                            skill == null ? null : skill.slug(), skill == null ? null : skill.name(),
                            requirement.importance(), requirement.status(), levels.get(requirement.skillId()));
                })
                .toList();
        return new PostingDtos.Detail(summary(posting, levels), posting.language(), posting.rawText(),
                requirements, posting.droppedTerms());
    }

    /** Skills that target postings ask for and that are not yet shown, heaviest first. */
    @Transactional(readOnly = true)
    public PostingDtos.Gaps gaps() {
        var levels = evidence.currentLevels();
        var skills = catalog.byId();
        var targets = postings.findByStatus(PostingStatus.TARGET);
        var asked = new HashMap<UUID, int[]>();
        var targetViews = new ArrayList<PostingDtos.Target>();
        for (var posting : targets) {
            targetViews.add(new PostingDtos.Target(
                    posting.id(), posting.title(), posting.company(), readiness(posting, levels)));
            var strongest = new HashMap<UUID, Integer>();
            posting.requirements().stream()
                    .filter(requirement -> requirement.status() == MappingStatus.MAPPED)
                    .forEach(requirement -> strongest.merge(
                            requirement.skillId(), requirement.importance().weight(), Math::max));
            strongest.forEach((skillId, weight) -> {
                var totals = asked.computeIfAbsent(skillId, ignored -> new int[2]);
                totals[0]++;
                totals[1] += weight;
            });
        }
        var gaps = asked.entrySet().stream()
                .filter(entry -> {
                    SkillLevel level = levels.get(entry.getKey());
                    return level == null || !level.isProven();
                })
                .map(entry -> {
                    var skill = skills.get(entry.getKey());
                    return new PostingDtos.Gap(skill.slug(), skill.name(), levels.get(entry.getKey()),
                            entry.getValue()[0], entry.getValue()[1]);
                })
                .sorted(Comparator.comparingInt(PostingDtos.Gap::weight).reversed()
                        .thenComparing(PostingDtos.Gap::skillName))
                .toList();
        return new PostingDtos.Gaps(targetViews, gaps);
    }

    private PostingDtos.Summary summary(Posting posting, Map<UUID, SkillLevel> levels) {
        return new PostingDtos.Summary(posting.id(), posting.title(), posting.company(), posting.location(),
                posting.status(), posting.foundAt(), posting.analysed(), readiness(posting, levels));
    }

    private static Readiness readiness(Posting posting, Map<UUID, SkillLevel> levels) {
        return ReadinessCalculator.calculate(posting.requirements().stream()
                .filter(requirement -> requirement.status() != MappingStatus.IGNORED)
                .map(requirement -> new ReadinessCalculator.Item(requirement.importance(),
                        requirement.status() == MappingStatus.MAPPED, levels.get(requirement.skillId())))
                .toList());
    }
}
