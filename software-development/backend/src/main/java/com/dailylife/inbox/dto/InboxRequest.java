package com.dailylife.inbox.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InboxRequest(
        @NotBlank(message = "Write something to capture.")
        @Size(max = 1000, message = "At most 1000 characters.")
        String text) {
}
