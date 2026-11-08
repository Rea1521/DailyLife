package com.dailylife.auth.dto;

import com.dailylife.user.dto.UserResponse;

/** refreshToken is only present for mobile clients; web clients get it as an httpOnly cookie. */
public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        String refreshToken,
        UserResponse user) {
}
