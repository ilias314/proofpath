package app.proofpath.posting;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class PostingController {

    record Id(UUID id) {
    }

    private final PostingService service;
    private final PostingViews views;

    PostingController(PostingService service, PostingViews views) {
        this.service = service;
        this.views = views;
    }

    @GetMapping("/postings")
    List<PostingDtos.Summary> list() {
        return views.list();
    }

    @PostMapping("/postings")
    ResponseEntity<Id> save(@Valid @RequestBody PostingDtos.NewPosting body) {
        var saved = service.save(body.text());
        return ResponseEntity.status(saved.created() ? HttpStatus.CREATED : HttpStatus.OK).body(new Id(saved.id()));
    }

    @GetMapping("/postings/{id}")
    PostingDtos.Detail get(@PathVariable UUID id) {
        return views.detail(id);
    }

    @PutMapping("/postings/{id}")
    PostingDtos.Detail update(@PathVariable UUID id, @Valid @RequestBody PostingDtos.PostingUpdate body) {
        service.update(id, body);
        return views.detail(id);
    }

    @DeleteMapping("/postings/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        service.delete(id);
    }

    @PostMapping("/postings/{id}/analysis")
    PostingDtos.Detail analyse(@PathVariable UUID id, @RequestParam(defaultValue = "false") boolean again) {
        service.analyse(id, again);
        return views.detail(id);
    }

    @PostMapping("/postings/{id}/requirements")
    PostingDtos.Detail add(@PathVariable UUID id, @Valid @RequestBody PostingDtos.NewRequirement body) {
        service.addRequirement(id, body);
        return views.detail(id);
    }

    @PatchMapping("/postings/{id}/requirements/{requirementId}")
    PostingDtos.Detail change(@PathVariable UUID id, @PathVariable UUID requirementId,
            @RequestBody PostingDtos.RequirementUpdate body) {
        service.updateRequirement(id, requirementId, body);
        return views.detail(id);
    }

    @DeleteMapping("/postings/{id}/requirements/{requirementId}")
    PostingDtos.Detail remove(@PathVariable UUID id, @PathVariable UUID requirementId) {
        service.removeRequirement(id, requirementId);
        return views.detail(id);
    }

    @GetMapping("/gaps")
    PostingDtos.Gaps gaps() {
        return views.gaps();
    }
}
