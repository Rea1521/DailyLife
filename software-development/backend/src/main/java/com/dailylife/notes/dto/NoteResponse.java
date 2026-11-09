package com.dailylife.notes.dto;

import java.time.Instant;
import java.util.UUID;

public record NoteResponse(UUID id, String title, String content, boolean pinned, Instant createdAt,
                           Instant updatedAt) {
}
