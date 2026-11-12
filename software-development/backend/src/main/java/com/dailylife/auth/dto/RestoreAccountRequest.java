package com.dailylife.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record RestoreAccountRequest(@NotBlank(message = "Token is required.") String token) {
}
