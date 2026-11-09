package com.dailylife.notes;

import com.dailylife.common.web.PageResponse;
import com.dailylife.notes.dto.NoteRequest;
import com.dailylife.notes.dto.NoteResponse;
import com.dailylife.notes.dto.PinRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notes")
public class NoteController {

    private final NoteService notes;

    public NoteController(NoteService notes) {
        this.notes = notes;
    }

    @GetMapping
    public PageResponse<NoteResponse> list(@AuthenticationPrincipal UUID userId,
                                           @RequestParam(required = false) String q,
                                           @RequestParam(defaultValue = "false") boolean pinned,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return notes.list(userId, q, pinned, page, size);
    }

    @PostMapping
    public ResponseEntity<NoteResponse> create(@AuthenticationPrincipal UUID userId,
                                               @Valid @RequestBody NoteRequest req) {
        NoteResponse n = notes.create(userId, req);
        return ResponseEntity.created(URI.create("/api/v1/notes/" + n.id())).body(n);
    }

    @GetMapping("/{id}")
    public NoteResponse get(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return notes.get(userId, id);
    }

    @PatchMapping("/{id}")
    public NoteResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                               @Valid @RequestBody NoteRequest req) {
        return notes.update(userId, id, req);
    }

    @PatchMapping("/{id}/pin")
    public NoteResponse pin(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                            @Valid @RequestBody PinRequest req) {
        return notes.pin(userId, id, req.pinned());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        notes.delete(userId, id);
        return ResponseEntity.noContent().build();
    }
}
