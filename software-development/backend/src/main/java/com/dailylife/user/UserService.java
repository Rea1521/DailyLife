package com.dailylife.user;

import com.dailylife.common.error.ApiException;
import com.dailylife.user.dto.ChangePasswordRequest;
import com.dailylife.user.dto.SettingsResponse;
import com.dailylife.user.dto.UpdateProfileRequest;
import com.dailylife.user.dto.UpdateSettingsRequest;
import com.dailylife.user.dto.UserResponse;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public API of the user module. Other modules call this service and never touch its repositories (NFR-17).
 */
@Service
public class UserService {

    public static final String DEFAULT_TIMEZONE = "Africa/Johannesburg";

    private final UserRepository users;
    private final UserSettingsRepository settings;
    private final DeletionLedgerRepository ledger;
    private final com.dailylife.config.AccountProperties accountProps;
    private final PasswordEncoder encoder;
    private final PasswordPolicy policy;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    // A fixed hash so login takes the same time whether or not the email exists.
    private final String dummyHash;

    public UserService(UserRepository users, UserSettingsRepository settings, DeletionLedgerRepository ledger,
                       com.dailylife.config.AccountProperties accountProps, PasswordEncoder encoder,
                       PasswordPolicy policy, ApplicationEventPublisher events, Clock clock) {
        this.users = users;
        this.settings = settings;
        this.ledger = ledger;
        this.accountProps = accountProps;
        this.encoder = encoder;
        this.policy = policy;
        this.events = events;
        this.clock = clock;
        this.dummyHash = encoder.encode("timing-equaliser-not-a-real-password");
    }

    @Transactional
    public UserResponse register(String name, String email, String rawPassword, String timezone) {
        String normalisedEmail = normaliseEmail(email);
        policy.check("password", rawPassword);
        String zone = timezone == null || timezone.isBlank() ? DEFAULT_TIMEZONE : validZone(timezone);
        if (users.existsByEmailIgnoreCase(normalisedEmail)) {
            throw ApiException.conflict("EMAIL_IN_USE", "This email is already registered.");
        }
        AppUser user = new AppUser(name.trim(), normalisedEmail, encoder.encode(rawPassword), clock.instant());
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflict("EMAIL_IN_USE", "This email is already registered.");
        }
        settings.save(new UserSettings(user.getId(), zone));
        return toResponse(user, zone);
    }

    /** Returns the user ID if the credentials are valid and the account is active. */
    @Transactional(readOnly = true)
    public Optional<UUID> authenticate(String email, String rawPassword) {
        Optional<AppUser> found = users.findByEmailIgnoreCase(normaliseEmail(email));
        if (found.isEmpty()) {
            encoder.matches(rawPassword, dummyHash);
            return Optional.empty();
        }
        AppUser user = found.get();
        boolean ok = encoder.matches(rawPassword, user.getPasswordHash());
        return ok && user.isActive() ? Optional.of(user.getId()) : Optional.empty();
    }

    @Transactional(readOnly = true)
    public Optional<UUID> findActiveIdByEmail(String email) {
        return users.findByEmailIgnoreCase(normaliseEmail(email)).filter(AppUser::isActive).map(AppUser::getId);
    }

    @Transactional(readOnly = true)
    public boolean isActive(UUID userId) {
        return users.findById(userId).map(AppUser::isActive).orElse(false);
    }

    @Transactional(readOnly = true)
    public String emailOf(UUID userId) {
        return load(userId).getEmail();
    }

    @Transactional(readOnly = true)
    public String nameOf(UUID userId) {
        return load(userId).getName();
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(UUID userId) {
        AppUser user = load(userId);
        return toResponse(user, loadSettings(userId).getTimezone());
    }

    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest req) {
        AppUser user = load(userId);
        if (req.name() != null) {
            user.rename(req.name().trim(), clock.instant());
        }
        if (req.email() != null) {
            String email = normaliseEmail(req.email());
            if (!email.equalsIgnoreCase(user.getEmail())) {
                if (users.existsByEmailIgnoreCase(email)) {
                    throw ApiException.conflict("EMAIL_IN_USE", "This email is already registered.");
                }
                user.changeEmail(email, clock.instant());
            }
        }
        return toResponse(user, loadSettings(userId).getTimezone());
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest req) {
        AppUser user = load(userId);
        if (!encoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw ApiException.validation("currentPassword", "Current password is incorrect.");
        }
        setPassword(user, req.newPassword(), "newPassword");
    }

    /** Used by the password-reset flow once the reset token has been verified. */
    @Transactional
    public void resetPassword(UUID userId, String newPassword) {
        setPassword(load(userId), newPassword, "password");
    }

    @Transactional(readOnly = true)
    public SettingsResponse getSettings(UUID userId) {
        return toResponse(loadSettings(userId));
    }

    @Transactional(readOnly = true)
    public ZoneId zoneOf(UUID userId) {
        return ZoneId.of(loadSettings(userId).getTimezone());
    }

    @Transactional
    public SettingsResponse updateSettings(UUID userId, UpdateSettingsRequest req) {
        UserSettings s = loadSettings(userId);
        if (req.timezone() != null) s.setTimezone(validZone(req.timezone()));
        if (req.theme() != null) s.setTheme(UserSettings.Theme.valueOf(req.theme()));
        if (req.pushEnabled() != null) s.setPushEnabled(req.pushEnabled());
        if (req.emailEnabled() != null) s.setEmailEnabled(req.emailEnabled());
        if (req.defaultReminderMinutes() != null) s.setDefaultReminderMinutes(req.defaultReminderMinutes());
        return toResponse(s);
    }

    /** FR-AUTH-10 / SADS 8.4 step 1. Requires the current password. */
    @Transactional
    public void requestDeletion(UUID userId, String password) {
        AppUser user = load(userId);
        if (password == null || !encoder.matches(password, user.getPasswordHash())) {
            throw ApiException.validation("password", "Password is incorrect.");
        }
        java.time.Instant now = clock.instant();
        user.markPendingDeletion(now);
        events.publishEvent(new AccountDeletionRequestedEvent(userId, now.plus(accountProps.deletionGrace())));
    }

    /** SADS 8.4 "Cancel": restores an account that is still inside the grace period. */
    @Transactional
    public boolean restore(UUID userId) {
        return users.findById(userId).filter(u -> u.getStatus() == AppUser.Status.PENDING_DELETION).map(u -> {
            u.restore(clock.instant());
            return true;
        }).orElse(false);
    }

    /** SADS 8.4 "Hard delete": nightly; removes accounts past the grace period and records them in the ledger. */
    @org.springframework.scheduling.annotation.Scheduled(cron = "0 41 2 * * *")
    @Transactional
    public int purgeDeletedAccounts() {
        java.time.Instant now = clock.instant();
        java.util.List<AppUser> due = users.findPendingDeletionBefore(now.minus(accountProps.deletionGrace()));
        for (AppUser u : due) {
            String hash = sha256(normaliseEmail(u.getEmail()));
            if (!ledger.existsById(hash)) ledger.save(new DeletionLedgerEntry(hash, now));
            settings.deleteById(u.getId());
            users.delete(u);
        }
        return due.size();
    }

    private static String sha256(String value) {
        try {
            var md = java.security.MessageDigest.getInstance("SHA-256");
            return java.util.HexFormat.of().formatHex(md.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private void setPassword(AppUser user, String newPassword, String field) {
        policy.check(field, newPassword);
        user.changePasswordHash(encoder.encode(newPassword), clock.instant());
        events.publishEvent(new PasswordChangedEvent(user.getId()));
    }

    private AppUser load(UUID userId) {
        return users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
    }

    private UserSettings loadSettings(UUID userId) {
        return settings.findById(userId).orElseThrow(() -> ApiException.notFound("Settings"));
    }

    static String normaliseEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String validZone(String zone) {
        try {
            return ZoneId.of(zone.trim()).getId();
        } catch (DateTimeException e) {
            throw ApiException.validation("timezone", "Unknown timezone. Use an IANA name such as Africa/Johannesburg.");
        }
    }

    private static UserResponse toResponse(AppUser u, String timezone) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), timezone, u.getCreatedAt());
    }

    private static SettingsResponse toResponse(UserSettings s) {
        return new SettingsResponse(s.getTimezone(), s.getTheme().name(), s.isPushEnabled(), s.isEmailEnabled(),
                s.getDefaultReminderMinutes());
    }
}
