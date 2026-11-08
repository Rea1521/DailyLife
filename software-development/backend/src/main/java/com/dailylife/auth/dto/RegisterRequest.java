package com.dailylife.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Name is required.") @Size(max = 100, message = "Name must be at most 100 characters.")
        String name,
        @NotBlank(message = "Email is required.") @Email(message = "Enter a valid email address.") @Size(max = 254)
        String email,
        @NotBlank(message = "Password is required.")
        String password,
        String timezone) {
}
