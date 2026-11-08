package com.dailylife.auth.dto;

/** Mobile clients send the refresh token in the body; web clients send none and rely on the cookie. */
public record RefreshRequest(String refreshToken) {
}
