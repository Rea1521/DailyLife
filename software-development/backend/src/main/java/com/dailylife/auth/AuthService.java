package com.dailylife.auth;

import com.dailylife.auth.dto.LoginRequest;
import com.dailylife.auth.dto.RegisterRequest;
import com.dailylife.auth.dto.TokenResponse;
import com.dailylife.common.error.ApiException;
import com.dailylife.common.mail.MailService;
import com.dailylife.common.ratelimit.RateLimiter;
import com.dailylife.config.AppProperties;
import com.dailylife.user.PasswordChangedEvent;
import com.dailylife.user.UserService;
import com.dailylife.user.dto.UserResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    /** Result of login or refresh: the raw refresh token is returned once and never stored. */
    public record Session(String accessToken, long expiresIn, String refreshToken, UserResponse user) {
        public TokenResponse toResponse(boolean includeRefreshToken) {
            return new TokenResponse(accessToken, "Bearer", expiresIn, includeRefreshToken ? refreshToken : null, user);
        }
    }

    private final UserService users;
    private final JwtService jwt;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordResetTokenRepository resetTokens;
    private final RateLimiter rateLimiter;
    private final MailService mail;
    private final AppProperties props;
    private final Clock clock;

    public AuthService(UserService users, JwtService jwt, RefreshTokenRepository refreshTokens,
                       PasswordResetTokenRepository resetTokens, RateLimiter rateLimiter, MailService mail,
                       AppProperties props, Clock clock) {
        this.users = users;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
        this.resetTokens = resetTokens;
        this.rateLimiter = rateLimiter;
        this.mail = mail;
        this.props = props;
        this.clock = clock;
    }

    /** FR-AUTH-01, FR-AUTH-02. */
    public UserResponse register(RegisterRequest req, String clientIp) {
        rateLimiter.check("register:ip:" + clientIp, props.rateLimit().perIpPerMinute());
        return users.register(req.name(), req.email(), req.password(), req.timezone());
    }

    /** FR-AUTH-03: wrong email and wrong password give the same 401. */
    @Transactional
    public Session login(LoginRequest req, String clientIp) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        rateLimiter.check("login:ip:" + clientIp, props.rateLimit().perIpPerMinute());
        rateLimiter.check("login:email:" + email, props.rateLimit().perEmailPerMinute());
        UUID userId = users.authenticate(email, req.password())
                .orElseThrow(() -> ApiException.unauthorized("Email or password is incorrect."));
        return newSession(userId, UUID.randomUUID());
    }

    /** FR-AUTH-04, BR-18: rotate on every use; reuse of a spent token revokes all of the user's sessions. */
    @Transactional(noRollbackFor = ApiException.class)
    public Session refresh(String rawRefreshToken) {
        Instant now = clock.instant();
        RefreshToken token = refreshTokens.findByTokenHash(Tokens.sha256(rawRefreshToken))
                .orElseThrow(AuthService::invalidSession);
        if (token.isUsed() && !token.isRevoked()) {
            log.warn("Refresh token reuse detected; revoking all sessions for a user");
            refreshTokens.revokeAllForUser(token.getUserId(), now);
            throw invalidSession();
        }
        if (token.isUsed() || token.isRevoked() || token.isExpired(now) || !users.isActive(token.getUserId())) {
            throw invalidSession();
        }
        token.markUsed(now);
        return newSession(token.getUserId(), token.getFamilyId());
    }

    /** FR-AUTH-05: idempotent. */
    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokens.findByTokenHash(Tokens.sha256(rawRefreshToken)).ifPresent(t -> t.revoke(clock.instant()));
    }

    /** FR-AUTH-06: same response whether or not the account exists. */
    @Transactional
    public void forgotPassword(String email, String clientIp) {
        String normalised = email.trim().toLowerCase(Locale.ROOT);
        rateLimiter.check("forgot:ip:" + clientIp, props.rateLimit().perIpPerMinute());
        rateLimiter.check("forgot:email:" + normalised, props.rateLimit().perEmailPerMinute());
        users.findActiveIdByEmail(normalised).ifPresent(userId -> {
            Instant now = clock.instant();
            resetTokens.invalidateAllForUser(userId, now, PasswordResetToken.PASSWORD_RESET);
            String raw = Tokens.newOpaqueToken();
            resetTokens.save(new PasswordResetToken(userId, Tokens.sha256(raw), now,
                    now.plus(props.security().passwordResetTtl())));
            String link = props.webBaseUrl() + "/reset-password?token=" + raw;
            long minutes = props.security().passwordResetTtl().toMinutes();
            mail.send(users.emailOf(userId), "Reset your DailyLife password",
                    "Hi " + users.nameOf(userId) + ",\n\n"
                            + "Use this link to choose a new password. It works once and expires in "
                            + minutes + " minutes:\n\n" + link + "\n\n"
                            + "If you didn't ask for this, you can ignore this email.\n\n- DailyLife");
        });
    }

    /** FR-AUTH-06, BR-19: single-use token; all sessions revoked afterwards (via PasswordChangedEvent). */
    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        Instant now = clock.instant();
        PasswordResetToken token = resetTokens.findByTokenHash(Tokens.sha256(rawToken))
                .filter(t -> t.isUsable(now) && PasswordResetToken.PASSWORD_RESET.equals(t.getPurpose()))
                .orElseThrow(() -> ApiException.badRequest("RESET_LINK_INVALID",
                        "This reset link has expired or was already used. Request a new one."));
        users.resetPassword(token.getUserId(), newPassword);
        token.markUsed(now);
    }

    /** SADS 8.4 step 1: revoke every session and email a single-use restore link valid for the grace period. */
    @EventListener
    @Transactional
    public void onAccountDeletionRequested(com.dailylife.user.AccountDeletionRequestedEvent event) {
        Instant now = clock.instant();
        refreshTokens.revokeAllForUser(event.userId(), now);
        resetTokens.invalidateAllForUser(event.userId(), now, PasswordResetToken.PASSWORD_RESET);
        resetTokens.invalidateAllForUser(event.userId(), now, PasswordResetToken.ACCOUNT_RESTORE);
        String raw = Tokens.newOpaqueToken();
        resetTokens.save(new PasswordResetToken(event.userId(), Tokens.sha256(raw), now, event.purgeAfter(),
                PasswordResetToken.ACCOUNT_RESTORE));
        String date = java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy")
                .format(event.purgeAfter().atZone(users.zoneOf(event.userId())));
        mail.send(users.emailOf(event.userId()), "Your DailyLife account is scheduled for deletion",
                "Hi " + users.nameOf(event.userId()) + ",\n\n"
                        + "We received a request to delete your DailyLife account. You have been signed out "
                        + "everywhere and your reminders are switched off.\n\n"
                        + "Your account and everything in it will be permanently deleted on " + date + ".\n\n"
                        + "Changed your mind? Restore your account with this link before then:\n\n"
                        + props.webBaseUrl() + "/restore-account?token=" + raw + "\n\n- DailyLife");
    }

    /** SADS 8.4 "Cancel": the restore link reactivates the account; the user then signs in again. */
    @Transactional
    public void restoreAccount(String rawToken) {
        Instant now = clock.instant();
        PasswordResetToken token = resetTokens.findByTokenHash(Tokens.sha256(rawToken))
                .filter(t -> t.isUsable(now) && PasswordResetToken.ACCOUNT_RESTORE.equals(t.getPurpose()))
                .orElseThrow(() -> ApiException.badRequest("RESTORE_LINK_INVALID",
                        "This restore link has expired or was already used."));
        if (!users.restore(token.getUserId())) {
            throw ApiException.badRequest("RESTORE_LINK_INVALID", "This account can no longer be restored.");
        }
        token.markUsed(now);
    }

    @EventListener
    @Transactional
    public void onPasswordChanged(PasswordChangedEvent event) {
        refreshTokens.revokeAllForUser(event.userId(), clock.instant());
    }

    /** Housekeeping: drop refresh tokens that expired more than a day ago. */
    @Scheduled(cron = "0 17 3 * * *")
    @Transactional
    public void purgeExpiredTokens() {
        refreshTokens.deleteExpiredBefore(clock.instant().minus(1, ChronoUnit.DAYS));
    }

    private Session newSession(UUID userId, UUID familyId) {
        Instant now = clock.instant();
        String raw = Tokens.newOpaqueToken();
        refreshTokens.save(new RefreshToken(userId, familyId, Tokens.sha256(raw), now,
                now.plus(props.security().refreshTokenTtl())));
        return new Session(jwt.issue(userId), jwt.expiresInSeconds(), raw, users.getProfile(userId));
    }

    private static ApiException invalidSession() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Your session has expired. Please log in again.");
    }
}
