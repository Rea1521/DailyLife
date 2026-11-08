package com.dailylife.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record ResetPasswordRequest(
        @NotBlank(message = "Token is required.") String token,
        @NotBlank(message = "Password is required.") String password) {
}
