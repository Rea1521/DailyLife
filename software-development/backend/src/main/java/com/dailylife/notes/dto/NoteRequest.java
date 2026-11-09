package com.dailylife.notes.dto;

import jakarta.validation.constraints.Size;

/** Create or PATCH a note; on PATCH only the fields sent change. A note needs a title or some content. */
public record NoteRequest(
        @Size(max = 200, message = "Title must be at most 200 characters.") String title,
        @Size(max = 100000, message = "Note is too long.") String content,
        Boolean pinned) {
}
