package com.dailylife.calendar;

import com.dailylife.calendar.dto.EventRequest;
import com.dailylife.calendar.dto.EventResponse;
import com.dailylife.common.error.ApiException;
import com.dailylife.common.recurrence.InvalidRecurrenceException;
import com.dailylife.common.recurrence.RecurrenceRule;
import com.dailylife.tasks.TaskService;
import com.dailylife.tasks.dto.TaskResponse;
import com.dailylife.user.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public API of the calendar module (FR-CAL-01..09, BR-06..BR-09). */
@Service
public class EventService {

    public enum Scope { THIS, ALL }

    private static final Duration MAX_WINDOW = Duration.ofDays(400);
    private static final int MAX_OCCURRENCES = 2000;

    private final EventRepository events;
    private final TaskEventLinkRepository links;
    private final TaskService tasks;
    private final UserService users;
    private final org.springframework.context.ApplicationEventPublisher publisher;
    private final Clock clock;

    public EventService(EventRepository events, TaskEventLinkRepository links, TaskService tasks, UserService users,
                        org.springframework.context.ApplicationEventPublisher publisher, Clock clock) {
        this.events = events;
        this.links = links;
        this.tasks = tasks;
        this.users = users;
        this.publisher = publisher;
        this.clock = clock;
    }

    // ---------------------------------------------------------------- queries

    /** All events and occurrences overlapping [from, to), sorted by start (FR-CAL-03, BR-06). */
    @Transactional(readOnly = true)
    public List<EventResponse> between(UUID userId, Instant from, Instant to) {
        if (!to.isAfter(from)) throw ApiException.validation("to", "'to' must be after 'from'.");
        if (Duration.between(from, to).compareTo(MAX_WINDOW) > 0) {
            throw ApiException.validation("to", "The window can be at most 400 days.");
        }
        List<EventResponse> out = new ArrayList<>();
        for (Event e : events.findSinglesOverlapping(userId, from, to)) {
            out.add(toResponse(e, null, e.getStartAt(), e.getEndAt(), null, null));
        }
        List<Event> series = events.findSeriesStartingBefore(userId, to);
        if (!series.isEmpty()) {
            Map<UUID, Map<Instant, Event>> exceptions = new HashMap<>();
            for (Event x : events.findExceptions(series.stream().map(Event::getId).toList())) {
                exceptions.computeIfAbsent(x.getRecurrenceParentId(), k -> new HashMap<>()).put(x.getRecurrenceId(), x);
            }
            for (Event master : series) {
                Map<Instant, Event> ex = exceptions.getOrDefault(master.getId(), Map.of());
                Duration length = master.duration();
                for (ZonedDateTime occ : rule(master.getRrule())
                        .between(anchor(master), from.minus(length), to, MAX_OCCURRENCES)) {
                    Instant start = occ.toInstant();
                    Event override = ex.get(start);
                    if (override != null) {
                        if (override.isCancelled()) continue;
                        if (override.getStartAt().isBefore(to) && override.getEndAt().isAfter(from)) {
                            out.add(toResponse(override, start, override.getStartAt(), override.getEndAt(),
                                    master, null));
                        }
                        continue;
                    }
                    Instant end = start.plus(length);
                    if (end.isAfter(from)) out.add(toResponse(master, start, start, end, master, null));
                }
            }
        }
        out.sort(Comparator.comparing(EventResponse::startAt).thenComparing(EventResponse::title));
        return out;
    }

    @Transactional(readOnly = true)
    public EventResponse get(UUID userId, UUID id) {
        Event e = load(userId, id);
        return toResponse(e, null, e.getStartAt(), e.getEndAt(), null, null, linkedTaskIds(e.getId()));
    }

    /** Events linked to a task, seen from the task's side (FR-CAL-06). */
    @Transactional(readOnly = true)
    public List<EventResponse> forTask(UUID userId, UUID taskId) {
        if (!tasks.exists(userId, taskId)) throw ApiException.notFound("Task");
        return links.findByTaskId(taskId).stream()
                .map(l -> events.findMaster(l.eventId(), userId))
                .flatMap(java.util.Optional::stream)
                .map(e -> toResponse(e, null, e.getStartAt(), e.getEndAt(), null, null))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> linkedTasks(UUID userId, UUID eventId) {
        Event e = load(userId, eventId);
        return tasks.getMany(userId, linkedTaskIds(e.getId()));
    }

    /** The first occurrence of the event starting at or after {@code notBefore}, if any (used by reminders). */
    @Transactional(readOnly = true)
    public java.util.Optional<EventResponse> nextOccurrence(UUID userId, UUID eventId, Instant notBefore) {
        Event master = load(userId, eventId);
        if (!master.isRecurring()) {
            return master.getStartAt().isBefore(notBefore) ? java.util.Optional.empty()
                    : java.util.Optional.of(toResponse(master, null, master.getStartAt(), master.getEndAt(), null, null));
        }
        Instant horizon = notBefore.plus(Duration.ofDays(366));
        return between(userId, notBefore, horizon).stream()
                .filter(o -> o.id().equals(eventId) && !o.startAt().isBefore(notBefore))
                .findFirst();
    }

    /** Every event, series and exception of the user, for the data export (FR-AUTH-09). */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> exportAll(UUID userId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Event e : events.findByUserId(userId)) {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("title", e.getTitle());
            m.put("description", e.getDescription());
            m.put("location", e.getLocation());
            m.put("startAt", e.getStartAt());
            m.put("endAt", e.getEndAt());
            m.put("allDay", e.isAllDay());
            m.put("timezone", e.getTimezone());
            m.put("rrule", e.getRrule());
            m.put("exceptionOf", e.getRecurrenceParentId());
            m.put("occurrenceStart", e.getRecurrenceId());
            m.put("cancelled", e.isCancelled());
            m.put("linkedTaskIds", linkedTaskIds(e.getId()));
            out.add(m);
        }
        return out;
    }

    // ---------------------------------------------------------------- commands

    @Transactional
    public EventResponse create(UUID userId, EventRequest req) {
        if (req.title() == null || req.title().isBlank()) throw ApiException.validation("title", "Title is required.");
        if (req.startAt() == null) throw ApiException.validation("startAt", "Start is required.");
        if (req.endAt() == null) throw ApiException.validation("endAt", "End is required.");
        Instant now = clock.instant();
        ZoneId zone = users.zoneOf(userId);
        boolean allDay = Boolean.TRUE.equals(req.allDay());
        Instant[] times = normaliseTimes(req.startAt(), req.endAt(), allDay, zone);
        Event e = new Event(userId, req.title().trim(), times[0], times[1], allDay, zone.getId(), now);
        e.setDescription(req.description(), now);
        e.setLocation(req.location(), now);
        if (req.rrule() != null && !req.rrule().isBlank()) {
            e.setRrule(validRule(req.rrule()), now);
        }
        events.save(e);
        return toResponse(e, null, e.getStartAt(), e.getEndAt(), null, conflicts(userId, e));
    }

    /** BR-06 / FR-CAL-05: scope THIS needs the occurrence start; it is stored as an exception row. */
    @Transactional
    public EventResponse update(UUID userId, UUID id, EventRequest req, Scope scope, Instant occurrence) {
        Instant now = clock.instant();
        Event master = load(userId, id);
        if (master.isRecurring() && scope == Scope.THIS) {
            if (req.rrule() != null || Boolean.TRUE.equals(req.clearRrule())) {
                throw ApiException.validation("rrule", "The repeat rule can only be changed for the whole series.");
            }
            Event ex = exceptionFor(master, requireOccurrence(occurrence), now);
            if (ex.isCancelled()) throw ApiException.notFound("Occurrence");
            applyContent(ex, req, now);
            applyTimes(ex, req, ZoneId.of(master.getTimezone()), now);
            events.save(ex);
            return toResponse(ex, ex.getRecurrenceId(), ex.getStartAt(), ex.getEndAt(), master, conflicts(userId, ex));
        }
        Instant oldStart = master.getStartAt();
        String oldRule = master.getRrule();
        applyContent(master, req, now);
        applyTimes(master, req, ZoneId.of(master.getTimezone()), now);
        if (Boolean.TRUE.equals(req.clearRrule())) {
            if (master.isRecurring()) {
                master.setRrule(null, now);
                events.deleteAllExceptions(master.getId());
            }
        } else if (req.rrule() != null && !req.rrule().isBlank()) {
            master.setRrule(validRule(req.rrule()), now);
        }
        boolean timingChanged = !master.getStartAt().equals(oldStart)
                || !java.util.Objects.equals(oldRule, master.getRrule());
        if (oldRule != null && master.isRecurring() && timingChanged) {
            // Future overrides no longer line up with the new pattern; past ones are kept (SADS 8.3).
            events.deleteExceptionsFrom(master.getId(), now);
        }
        if (timingChanged) {
            events.flush();
            publisher.publishEvent(new EventTimingChangedEvent(userId, master.getId()));
        }
        return toResponse(master, null, master.getStartAt(), master.getEndAt(), null, conflicts(userId, master));
    }

    @Transactional
    public void delete(UUID userId, UUID id, Scope scope, Instant occurrence) {
        Instant now = clock.instant();
        Event master = load(userId, id);
        if (master.isRecurring() && scope == Scope.THIS) {
            Event ex = exceptionFor(master, requireOccurrence(occurrence), now);
            ex.cancel(now);
            events.save(ex);
            return;
        }
        events.delete(master);
    }

    @Transactional
    public void link(UUID userId, UUID eventId, UUID taskId) {
        Event e = load(userId, eventId);
        if (!tasks.exists(userId, taskId)) throw ApiException.notFound("Task");
        TaskEventLink.Key key = new TaskEventLink.Key(taskId, e.getId());
        if (!links.existsById(key)) links.save(new TaskEventLink(taskId, e.getId()));
    }

    @Transactional
    public void unlink(UUID userId, UUID eventId, UUID taskId) {
        Event e = load(userId, eventId);
        links.deleteById(new TaskEventLink.Key(taskId, e.getId()));
    }

    // ---------------------------------------------------------------- internals

    private Event exceptionFor(Event master, Instant occurrence, Instant now) {
        return events.findException(master.getId(), occurrence).orElseGet(() -> {
            if (!rule(master.getRrule()).isOccurrence(anchor(master), occurrence)) {
                throw ApiException.notFound("Occurrence");
            }
            return master.exceptionFor(occurrence, now);
        });
    }

    private static Instant requireOccurrence(Instant occurrence) {
        if (occurrence == null) {
            throw ApiException.validation("occurrence", "Say which occurrence to change (occurrence=<start time>).");
        }
        return occurrence;
    }

    private static void applyContent(Event e, EventRequest req, Instant now) {
        if (req.title() != null) e.setTitle(req.title().trim(), now);
        if (req.description() != null) e.setDescription(req.description(), now);
        if (req.location() != null) e.setLocation(req.location(), now);
    }

    private static void applyTimes(Event e, EventRequest req, ZoneId zone, Instant now) {
        if (req.startAt() == null && req.endAt() == null && req.allDay() == null) return;
        boolean allDay = req.allDay() != null ? req.allDay() : e.isAllDay();
        OffsetDateTime start = req.startAt() != null ? req.startAt() : e.getStartAt().atZone(zone).toOffsetDateTime();
        OffsetDateTime end;
        if (req.endAt() != null) {
            end = req.endAt();
        } else if (e.isAllDay() && allDay) {
            end = e.getEndAt().atZone(zone).minusDays(1).toOffsetDateTime();   // stored end is exclusive
        } else {
            end = start.plus(e.duration());
        }
        Instant[] t = normaliseTimes(start, end, allDay, zone);
        e.setTimes(t[0], t[1], allDay, now);
    }

    /** BR-08: end after start; all-day runs from 00:00 of the first day to 00:00 after the last day. */
    private static Instant[] normaliseTimes(OffsetDateTime start, OffsetDateTime end, boolean allDay, ZoneId zone) {
        if (allDay) {
            LocalDate first = start.atZoneSameInstant(zone).toLocalDate();
            LocalDate last = end.atZoneSameInstant(zone).toLocalDate();
            if (last.isBefore(first)) throw ApiException.validation("endAt", "The last day cannot be before the first.");
            return new Instant[] {first.atStartOfDay(zone).toInstant(), last.plusDays(1).atStartOfDay(zone).toInstant()};
        }
        if (!end.toInstant().isAfter(start.toInstant())) {
            throw ApiException.validation("endAt", "End must be after start.");
        }
        return new Instant[] {start.toInstant(), end.toInstant()};
    }

    /** BR-09: overlaps with other timed events at the same time; all-day events are not counted. */
    private List<EventResponse.Conflict> conflicts(UUID userId, Event e) {
        if (e.isAllDay()) return List.of();
        UUID seriesId = e.getRecurrenceParentId() != null ? e.getRecurrenceParentId() : e.getId();
        return between(userId, e.getStartAt(), e.getEndAt()).stream()
                .filter(o -> !o.id().equals(seriesId) && !o.allDay())
                .map(o -> new EventResponse.Conflict(o.id(), o.occurrenceStart(), o.title(), o.startAt(), o.endAt()))
                .toList();
    }

    private List<UUID> linkedTaskIds(UUID eventId) {
        return links.findByEventId(eventId).stream().map(TaskEventLink::taskId).toList();
    }

    private Event load(UUID userId, UUID id) {
        return events.findMaster(id, userId).orElseThrow(() -> ApiException.notFound("Event"));
    }

    private static ZonedDateTime anchor(Event master) {
        return master.getStartAt().atZone(ZoneId.of(master.getTimezone()));
    }

    private static RecurrenceRule rule(String rrule) {
        return RecurrenceRule.parse(rrule);
    }

    private static String validRule(String rrule) {
        try {
            RecurrenceRule.parse(rrule);
            return rrule.trim().toUpperCase(Locale.ROOT);
        } catch (InvalidRecurrenceException e) {
            throw ApiException.validation("rrule", e.getMessage());
        }
    }

    private static EventResponse toResponse(Event e, Instant occurrenceStart, Instant start, Instant end,
                                            Event master, List<EventResponse.Conflict> conflicts) {
        return toResponse(e, occurrenceStart, start, end, master, conflicts, null);
    }

    private static EventResponse toResponse(Event e, Instant occurrenceStart, Instant start, Instant end,
                                            Event master, List<EventResponse.Conflict> conflicts,
                                            List<UUID> linkedTaskIds) {
        UUID id = master != null ? master.getId() : e.getId();
        String rrule = master != null ? master.getRrule() : e.getRrule();
        return new EventResponse(id, occurrenceStart, e.getTitle(), e.getDescription(), e.getLocation(), start, end,
                e.isAllDay(), e.getTimezone(), rrule, rrule != null, linkedTaskIds, conflicts);
    }
}
