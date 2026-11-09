package com.dailylife.common.recurrence;

/** Thrown for a repeat rule DailyLife cannot interpret; mapped to a 422 on the rrule field. */
public class InvalidRecurrenceException extends RuntimeException {

    public InvalidRecurrenceException(String message) {
        super(message);
    }
}
