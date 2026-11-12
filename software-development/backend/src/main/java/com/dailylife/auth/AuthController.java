package com.dailylife.auth;

import com.dailylife.auth.dto.ForgotPasswordRequest;
import com.dailylife.auth.dto.LoginRequest;
import com.dailylife.auth.dto.MessageResponse;
import com.dailylife.auth.dto.RefreshRequest;
import com.dailylife.auth.dto.RegisterRequest;
import com.dailylife.auth.dto.ResetPasswordRequest;
import com.dailylife.auth.dto.TokenResponse;
import com.dailylife.common.error.ApiException;
import com.dailylife.common.web.ClientIp;
import com.dailylife.config.AppProperties;
import com.dailylife.user.dto.UserResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Duration;
import java.util.Arrays;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Auth endpoints (SADS 11.5). Web clients get the refresh token as an httpOnly cookie and must send
 * X-CSRF: 1 on refresh/logout; mobile clients (X-Client: mobile) get and send it in the body.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    static final String REFRESH_COOKIE = "dl_refresh";
    static final String COOKIE_PATH = "/api/v1/auth";

    private final AuthService auth;
    private final AppProperties props;

    public AuthController(AuthService auth, AppProperties props) {
        this.auth = auth;
        this.props = props;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest req, HttpServletRequest http) {
        UserResponse user = auth.register(req, ClientIp.of(http));
        return ResponseEntity.created(URI.create("/api/v1/users/me")).body(user);
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest req,
                                               @RequestHeader(value = "X-Client", required = false) String client,
                                               HttpServletRequest http) {
        AuthService.Session session = auth.login(req, ClientIp.of(http));
        return respond(session, isMobile(client));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@RequestBody(required = false) RefreshRequest body,
                                                 HttpServletRequest http) {
        if (body != null && body.refreshToken() != null && !body.refreshToken().isBlank()) {
            return respond(auth.refresh(body.refreshToken()), true);
        }
        String cookie = requireCookieRequest(http);
        return respond(auth.refresh(cookie), false);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) RefreshRequest body, HttpServletRequest http) {
        if (body != null && body.refreshToken() != null && !body.refreshToken().isBlank()) {
            auth.logout(body.refreshToken());
            return ResponseEntity.noContent().build();
        }
        String cookie = readCookie(http);
        if (cookie != null) {
            checkCsrf(http);
            auth.logout(cookie);
        }
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO)).build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<MessageResponse> forgot(@Valid @RequestBody ForgotPasswordRequest req,
                                                  HttpServletRequest http) {
        auth.forgotPassword(req.email(), ClientIp.of(http));
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new MessageResponse("If an account exists for that email, a reset link is on its way."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> reset(@Valid @RequestBody ResetPasswordRequest req) {
        auth.resetPassword(req.token(), req.password());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/restore-account")
    public ResponseEntity<MessageResponse> restore(@Valid @RequestBody com.dailylife.auth.dto.RestoreAccountRequest req) {
        auth.restoreAccount(req.token());
        return ResponseEntity.ok(new MessageResponse("Your account has been restored. You can sign in again."));
    }

    private ResponseEntity<TokenResponse> respond(AuthService.Session s, boolean mobile) {
        var builder = ResponseEntity.ok();
        if (!mobile) {
            builder.header(HttpHeaders.SET_COOKIE,
                    refreshCookie(s.refreshToken(), props.security().refreshTokenTtl()));
        }
        return builder.body(s.toResponse(mobile));
    }

    private String requireCookieRequest(HttpServletRequest http) {
        String cookie = readCookie(http);
        if (cookie == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED",
                    "Your session has expired. Please log in again.");
        }
        checkCsrf(http);
        return cookie;
    }

    /** DEC-03: SameSite cookie + required custom header + Origin allow-list. */
    private void checkCsrf(HttpServletRequest http) {
        if (!"1".equals(http.getHeader("X-CSRF"))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "CSRF_HEADER_MISSING", "Missing X-CSRF header.");
        }
        String origin = http.getHeader(HttpHeaders.ORIGIN);
        if (origin != null && !props.cors().allowedOrigins().contains(origin)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ORIGIN_NOT_ALLOWED", "Origin not allowed.");
        }
    }

    private static String readCookie(HttpServletRequest http) {
        Cookie[] cookies = http.getCookies();
        if (cookies == null) {
            return null;
        }
        return Arrays.stream(cookies).filter(c -> REFRESH_COOKIE.equals(c.getName()))
                .map(Cookie::getValue).filter(v -> v != null && !v.isBlank()).findFirst().orElse(null);
    }

    private String refreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(props.security().cookieSecure())
                .sameSite(props.security().cookieSameSite())
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build()
                .toString();
    }

    private static boolean isMobile(String client) {
        return "mobile".equalsIgnoreCase(client);
    }
}
