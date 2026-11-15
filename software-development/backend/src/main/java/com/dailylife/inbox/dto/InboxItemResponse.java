package com.dailylife.inbox.dto;

import java.time.Instant;
import java.util.UUID;

public record InboxItemResponse(UUID id, String text, Instant createdAt, Instant processedAt, String convertedType,
                                UUID convertedId) {
}
