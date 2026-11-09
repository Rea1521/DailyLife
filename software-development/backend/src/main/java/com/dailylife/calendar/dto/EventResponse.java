package com.dailylife.calendar.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * An event or one occurrence of a repeating event. For occurrences, {@code id} is the series and
 * {@code occurrenceStart} identifies the occurrence (pass it as ?occurrence= when editing just this one).
 */
public record EventResponse(
        UUID id,
        Instant occurrenceStart,
        String title,
        String description,
        String location,
        Instant startAt,
        Instant endAt,
        boolean allDay,
        String timezone,
        String rrule,
        boolean recurring,
        List<UUID> linkedTaskIds,
        List<Conflict> conflicts) {

    /** BR-09: overlapping events are a warning, never a block. */
    public record Conflict(UUID id, Instant occurrenceStart, String title, Instant startAt, Instant endAt) {
    }
}
