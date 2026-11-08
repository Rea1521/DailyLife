package com.dailylife.user.dto;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(UUID id, String name, String email, String timezone, Instant createdAt) {
}
