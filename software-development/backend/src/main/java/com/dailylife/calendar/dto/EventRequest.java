package com.dailylife.calendar.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

/**
 * Create (title, startAt, endAt required) or PATCH (only fields sent change) an event.
 * For all-day events startAt and endAt give the first and last day (inclusive); times are ignored.
 */
public record EventRequest(
        @Size(min = 1, max = 200, message = "Title must be 1 to 200 characters.")
        @Pattern(regexp = "(?s).*\\S.*", message = "Title is required.")
        String title,
        @Size(max = 10000) String description,
        @Size(max = 200) String location,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        Boolean allDay,
        @Size(max = 255) String rrule,
        Boolean clearRrule) {
}
