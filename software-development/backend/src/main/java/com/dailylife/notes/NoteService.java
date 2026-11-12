package com.dailylife.notes;

import com.dailylife.common.error.ApiException;
import com.dailylife.common.web.PageResponse;
import com.dailylife.notes.dto.NoteRequest;
import com.dailylife.notes.dto.NoteResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public API of the notes module (FR-NOTE-01..05, BR-15). */
@Service
public class NoteService {

    private final NoteRepository notes;
    private final Clock clock;

    public NoteService(NoteRepository notes, Clock clock) {
        this.notes = notes;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<NoteResponse> list(UUID userId, String q, boolean pinnedOnly, int page, int size) {
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<Note> result;
        if (q != null && !q.isBlank()) {
            List<UUID> ids = notes.searchIds(userId, q.trim());
            if (ids.isEmpty()) return new PageResponse<>(List.of(), pr.getPageNumber(), pr.getPageSize(), 0);
            result = notes.listByIds(userId, ids, pr);
            if (pinnedOnly) {
                return new PageResponse<>(result.getContent().stream().filter(Note::isPinned)
                        .map(NoteService::toResponse).toList(), pr.getPageNumber(), pr.getPageSize(),
                        result.getContent().stream().filter(Note::isPinned).count());
            }
        } else {
            result = notes.list(userId, pinnedOnly, pr);
        }
        return PageResponse.of(result, NoteService::toResponse);
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> pinned(UUID userId, int limit) {
        return notes.list(userId, true, PageRequest.of(0, limit)).map(NoteService::toResponse).getContent();
    }

    /** Every note of the user, for the data export (FR-AUTH-09). */
    @Transactional(readOnly = true)
    public List<NoteResponse> exportAll(UUID userId) {
        return notes.list(userId, false, org.springframework.data.domain.Pageable.unpaged())
                .map(NoteService::toResponse).getContent();
    }

    @Transactional(readOnly = true)
    public NoteResponse get(UUID userId, UUID id) {
        return toResponse(load(userId, id));
    }

    @Transactional
    public NoteResponse create(UUID userId, NoteRequest req) {
        String title = req.title() == null ? "" : req.title().trim();
        String content = req.content() == null ? "" : req.content();
        if (title.isBlank() && content.isBlank()) {
            throw ApiException.validation("title", "Give the note a title or some content.");
        }
        Note n = new Note(userId, title, content, Boolean.TRUE.equals(req.pinned()), clock.instant());
        return toResponse(notes.save(n));
    }

    @Transactional
    public NoteResponse update(UUID userId, UUID id, NoteRequest req) {
        Instant now = clock.instant();
        Note n = load(userId, id);
        n.edit(req.title() == null ? null : req.title().trim(), req.content(), now);
        if (n.isEmpty()) {
            throw ApiException.validation("title", "Give the note a title or some content.");
        }
        if (req.pinned() != null) n.pin(req.pinned(), now);
        return toResponse(n);
    }

    @Transactional
    public NoteResponse pin(UUID userId, UUID id, boolean pinned) {
        Note n = load(userId, id);
        n.pin(pinned, clock.instant());
        return toResponse(n);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        notes.delete(load(userId, id));
    }

    private Note load(UUID userId, UUID id) {
        return notes.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Note"));
    }

    private static NoteResponse toResponse(Note n) {
        return new NoteResponse(n.getId(), n.getTitle(), n.getContent(), n.isPinned(), n.getCreatedAt(),
                n.getUpdatedAt());
    }
}
