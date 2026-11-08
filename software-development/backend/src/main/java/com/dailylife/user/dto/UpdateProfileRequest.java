package com.dailylife.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** PATCH /users/me: only the fields sent are changed. */
public record UpdateProfileRequest(
        @Size(min = 1, max = 100, message = "Name must be 1 to 100 characters.")
        @Pattern(regexp = ".*\\S.*", message = "Name must not be blank.")
        String name,
        @Email(message = "Enter a valid email address.")
        @Size(max = 254)
        String email) {
}
