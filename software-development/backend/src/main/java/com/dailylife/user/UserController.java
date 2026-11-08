package com.dailylife.user;

import com.dailylife.user.dto.ChangePasswordRequest;
import com.dailylife.user.dto.SettingsResponse;
import com.dailylife.user.dto.UpdateProfileRequest;
import com.dailylife.user.dto.UpdateSettingsRequest;
import com.dailylife.user.dto.UserResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
public class UserController {

    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @GetMapping
    public UserResponse me(@AuthenticationPrincipal UUID userId) {
        return users.getProfile(userId);
    }

    @PatchMapping
    public UserResponse update(@AuthenticationPrincipal UUID userId, @Valid @RequestBody UpdateProfileRequest req) {
        return users.updateProfile(userId, req);
    }

    @PostMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal UUID userId,
                                               @Valid @RequestBody ChangePasswordRequest req) {
        users.changePassword(userId, req);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/settings")
    public SettingsResponse settings(@AuthenticationPrincipal UUID userId) {
        return users.getSettings(userId);
    }

    @PatchMapping("/settings")
    public SettingsResponse updateSettings(@AuthenticationPrincipal UUID userId,
                                           @Valid @RequestBody UpdateSettingsRequest req) {
        return users.updateSettings(userId, req);
    }
}
