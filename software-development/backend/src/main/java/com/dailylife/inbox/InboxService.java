package com.dailylife.inbox;

import com.dailylife.calendar.EventService;
import com.dailylife.calendar.dto.EventRequest;
import com.dailylife.common.error.ApiException;
import com.dailylife.inbox.dto.ConvertRequest;
import com.dailylife.inbox.dto.InboxItemResponse;
import com.dailylife.notes.NoteService;
import com.dailylife.notes.dto.NoteRequest;
import com.dailylife.tasks.TaskService;
import com.dailylife.tasks.dto.CreateTaskRequest;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public API of the Life Inbox (FR-INBOX): capture a thought in one line now, decide later whether it is a
 * task, an event or a note. Nothing is converted without the user choosing the type.
 */
@Service
public class InboxService {

    private static final int TITLE_MAX = 200;

    private final InboxRepository inbox;
    private final TaskService tasks;
    private final EventService events;
    private final NoteService notes;
    private final Clock clock;

    public InboxService(InboxRepository inbox, TaskService tasks, EventService events, NoteService notes,
                        Clock clock) {
        this.inbox = inbox;
        this.tasks = tasks;
        this.events = events;
        this.notes = notes;
        this.clock = clock;
    }

    /** Items still waiting to be sorted, newest first. */
    @Transactional(readOnly = true)
    public List<InboxItemResponse> waiting(UUID userId) {
        return inbox.findByUserIdAndProcessedAtIsNullOrderByCreatedAtDesc(userId).stream()
                .map(InboxService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public long waitingCount(UUID userId) {
        return inbox.countByUserIdAndProcessedAtIsNull(userId);
    }

    @Transactional(readOnly = true)
    public List<InboxItemResponse> exportAll(UUID userId) {
        return inbox.findByUserIdOrderByCreatedAtAsc(userId).stream().map(InboxService::toResponse).toList();
    }

    @Transactional
    public InboxItemResponse capture(UUID userId, String text) {
        return toResponse(inbox.save(new InboxItem(userId, text.trim(), clock.instant())));
    }

    @Transactional
    public InboxItemResponse edit(UUID userId, UUID id, String text) {
        InboxItem item = loadWaiting(userId, id);
        item.setText(text.trim());
        return toResponse(item);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        inbox.delete(load(userId, id));
    }

    /** Turns the item into a task, event or note and takes it out of the inbox. */
    @Transactional
    public InboxItemResponse convert(UUID userId, UUID id, ConvertRequest req) {
        InboxItem item = loadWaiting(userId, id);
        String text = item.getText();
        String title = text.length() <= TITLE_MAX ? text : text.substring(0, TITLE_MAX - 1).trim() + "…";
        String rest = text.length() <= TITLE_MAX ? null : text;
        UUID createdId;
        switch (req.type()) {
            case "TASK" -> createdId = tasks.create(userId,
                    new CreateTaskRequest(title, rest, null, null, req.dueAt(), null, null, null, null)).id();
            case "EVENT" -> {
                if (req.startAt() == null || req.endAt() == null) {
                    throw ApiException.validation("startAt", "An event needs a start and an end time.");
                }
                createdId = events.create(userId,
                        new EventRequest(title, rest, null, req.startAt(), req.endAt(), false, null, null)).id();
            }
            default -> createdId = notes.create(userId, new NoteRequest(title, text, false)).id();
        }
        item.converted(req.type(), createdId, clock.instant());
        return toResponse(item);
    }

    private InboxItem load(UUID userId, UUID id) {
        return inbox.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Inbox item"));
    }

    private InboxItem loadWaiting(UUID userId, UUID id) {
        InboxItem item = load(userId, id);
        if (item.getProcessedAt() != null) {
            throw ApiException.conflict("INBOX_ITEM_SORTED", "This item was already sorted.");
        }
        return item;
    }

    private static InboxItemResponse toResponse(InboxItem i) {
        return new InboxItemResponse(i.getId(), i.getText(), i.getCreatedAt(), i.getProcessedAt(),
                i.getConvertedType(), i.getConvertedId());
    }
}
