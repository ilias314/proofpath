package app.proofpath.posting;

import app.proofpath.catalog.CatalogService;
import app.proofpath.common.ApiException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "posting")
class Posting {

    @Id
    private UUID id;
    private String title;
    private String company;
    private String location;
    private String language;
    @Column(name = "raw_text")
    private String rawText;
    @Column(name = "text_hash")
    private String textHash;
    @Enumerated(EnumType.STRING)
    private PostingStatus status;
    @Column(name = "found_at")
    private Instant foundAt;
    @Column(name = "analysed_at")
    private Instant analysedAt;
    @Column(name = "dropped_terms")
    private String droppedTerms;
    @Version
    private Long version;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "posting_id", nullable = false)
    @OrderBy("importance, rawText")
    @BatchSize(size = 50)
    private List<Requirement> requirements = new ArrayList<>();

    protected Posting() {
    }

    Posting(String rawText, String textHash) {
        this.id = UUID.randomUUID();
        this.rawText = rawText;
        this.textHash = textHash;
        this.status = PostingStatus.SAVED;
        this.foundAt = Instant.now();
    }

    /** Replaces what a model extracted before. What the user added or corrected stays. */
    void applyAnalysis(PostingAnalyzer.Analysis analysis) {
        requirements.removeIf(requirement -> !requirement.editedByUser());
        this.title = title == null ? analysis.title() : title;
        this.company = company == null ? analysis.company() : company;
        this.location = analysis.location();
        this.language = analysis.language();
        this.droppedTerms = analysis.dropped().isEmpty() ? null : String.join("\n", analysis.dropped());
        this.analysedAt = Instant.now();
        var takenSkills = requirements.stream().map(Requirement::skillId).filter(java.util.Objects::nonNull).toList();
        var takenTerms = requirements.stream()
                .map(requirement -> CatalogService.normalise(requirement.rawText()))
                .toList();
        analysis.requirements().stream()
                .filter(found -> found.skillId() == null || !takenSkills.contains(found.skillId()))
                .filter(found -> !takenTerms.contains(CatalogService.normalise(found.rawText())))
                .forEach(found -> requirements.add(
                        new Requirement(found.rawText(), found.skillId(), found.importance(), false)));
    }

    Requirement requirement(UUID requirementId) {
        return requirements.stream()
                .filter(requirement -> requirement.id().equals(requirementId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("The requirement"));
    }

    void add(Requirement requirement) {
        requirements.add(requirement);
    }

    void remove(UUID requirementId) {
        requirements.remove(requirement(requirementId));
    }

    void rename(String title, String company) {
        this.title = title;
        this.company = company;
    }

    void markAs(PostingStatus status) {
        this.status = status;
    }

    UUID id() {
        return id;
    }

    String title() {
        return title;
    }

    String company() {
        return company;
    }

    String location() {
        return location;
    }

    String language() {
        return language;
    }

    String rawText() {
        return rawText;
    }

    PostingStatus status() {
        return status;
    }

    Instant foundAt() {
        return foundAt;
    }

    boolean analysed() {
        return analysedAt != null;
    }

    List<String> droppedTerms() {
        return droppedTerms == null ? List.of() : List.of(droppedTerms.split("\n"));
    }

    List<Requirement> requirements() {
        return requirements;
    }
}
