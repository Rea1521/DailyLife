package com.dailylife.goals.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MilestoneRequest(
        @Size(min = 1, max = 200, message = "Title must be 1 to 200 characters.")
        @Pattern(regexp = "(?s).*\\S.*", message = "Title is required.")
        String title,
        Boolean done) {
}
