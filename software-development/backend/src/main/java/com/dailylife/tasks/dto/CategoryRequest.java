package com.dailylife.tasks.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Create (name required) or update (only fields sent) a task category. */
public record CategoryRequest(
        @Size(min = 1, max = 50, message = "Name must be 1 to 50 characters.") String name,
        @Pattern(regexp = "#[0-9A-Fa-f]{6}", message = "Colour must look like #7C6CF2.") String color) {
}
