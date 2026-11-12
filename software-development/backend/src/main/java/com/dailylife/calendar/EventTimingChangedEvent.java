package com.dailylife.calendar;

import java.util.UUID;

/** An event's start, end or repeat rule changed for the whole series; relative reminders are recalculated. */
public record EventTimingChangedEvent(UUID userId, UUID eventId) {
}
