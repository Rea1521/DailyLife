package com.dailylife.notes.dto;

import jakarta.validation.constraints.NotNull;

public record PinRequest(@NotNull(message = "pinned is required.") Boolean pinned) {
}
