package app.proofpath.posting;

import app.proofpath.catalog.CatalogService;
import app.proofpath.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Write side. No database transaction stays open while the model is working. */
@Service
class PostingService {

    record Saved(UUID id, boolean created) {
    }

    private final PostingRepository postings;
    private final PostingAnalyzer analyzer;
    private final CatalogService catalog;
    private final TransactionTemplate transaction;
    private final Set<UUID> running = ConcurrentHashMap.newKeySet();

    PostingService(PostingRepository postings, PostingAnalyzer analyzer, CatalogService catalog,
            TransactionTemplate transaction) {
        this.postings = postings;
        this.analyzer = analyzer;
        this.catalog = catalog;
        this.transaction = transaction;
    }

    /** The text is stored before any AI call, and the same text is stored only once. */
    Saved save(String text) {
        String clean = text.strip();
        String hash = hash(CatalogService.normalise(clean));
        return transaction.execute(status -> postings.findByTextHash(hash)
                .map(existing -> new Saved(existing.id(), false))
                .orElseGet(() -> new Saved(postings.save(new Posting(clean, hash)).id(), true)));
    }

    /** A posting that was analysed once is only sent again when the user asks for it. */
    void analyse(UUID id, boolean again) {
        if (!running.add(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_RUNNING", "This posting is being analysed.");
        }
        try {
            var posting = transaction.execute(status -> find(id));
            if (posting.analysed() && !again) {
                return;
            }
            var analysis = analyzer.analyse(posting.rawText());
            change(id, current -> current.applyAnalysis(withNewSkills(analysis)));
        } finally {
            running.remove(id);
        }
    }

    void update(UUID id, PostingDtos.PostingUpdate update) {
        change(id, posting -> {
            posting.rename(blankToNull(update.title()), blankToNull(update.company()));
            posting.markAs(update.status());
        });
    }

    void delete(UUID id) {
        transaction.executeWithoutResult(status -> postings.delete(find(id)));
    }

    void addRequirement(UUID id, PostingDtos.NewRequirement added) {
        UUID skillId = added.skillSlug() == null ? null : catalog.require(added.skillSlug()).id();
        change(id, posting -> posting.add(
                new Requirement(added.rawText().strip(), skillId, added.importance(), true)));
    }

    /** Resolving an unknown term also resolves it in other postings and remembers the name. */
    void updateRequirement(UUID id, UUID requirementId, PostingDtos.RequirementUpdate update) {
        UUID skillId = update.skillSlug() == null ? null : catalog.require(update.skillSlug()).id();
        transaction.executeWithoutResult(status -> {
            var requirement = find(id).requirement(requirementId);
            if (skillId != null) {
                if (requirement.status() == MappingStatus.UNKNOWN) {
                    resolveElsewhere(requirement.rawText(), skillId);
                    catalog.learnAlias(skillId, requirement.rawText());
                }
                requirement.mapTo(skillId);
            }
            if (update.importance() != null) {
                requirement.weigh(update.importance());
            }
            if (update.ignored() != null) {
                if (update.ignored()) {
                    requirement.ignore();
                } else {
                    requirement.restore();
                }
            }
        });
    }

    void removeRequirement(UUID id, UUID requirementId) {
        change(id, posting -> posting.remove(requirementId));
    }

    private PostingAnalyzer.Analysis withNewSkills(PostingAnalyzer.Analysis analysis) {
        var requirements = analysis.requirements().stream()
                .map(found -> found.newCategory() == null ? found : new PostingAnalyzer.Found(
                        found.rawText(), catalog.findOrAdd(found.rawText(), found.newCategory()),
                        found.importance(), null))
                .toList();
        return new PostingAnalyzer.Analysis(analysis.title(), analysis.company(), analysis.location(),
                analysis.language(), requirements, analysis.dropped());
    }

    private void resolveElsewhere(String term, UUID skillId) {
        String key = CatalogService.normalise(term);
        postings.findAll().stream()
                .flatMap(posting -> posting.requirements().stream())
                .filter(other -> other.status() == MappingStatus.UNKNOWN
                        && CatalogService.normalise(other.rawText()).equals(key))
                .forEach(other -> other.mapTo(skillId));
    }

    private void change(UUID id, Consumer<Posting> action) {
        transaction.executeWithoutResult(status -> action.accept(find(id)));
    }

    private Posting find(UUID id) {
        var posting = postings.findById(id).orElseThrow(() -> ApiException.notFound("The posting"));
        posting.requirements().size();
        return posting;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String hash(String text) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
