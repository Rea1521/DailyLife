package com.dailylife.common.ratelimit;

import com.dailylife.common.error.ApiException;
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * In-memory sliding-window rate limiter for the auth endpoints (NFR-04).
 * Good for a single instance; move to Redis if the API is ever scaled out.
 */
@Component
public class RateLimiter {

    private static final long WINDOW_MILLIS = 60_000;

    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();
    private final Clock clock;

    public RateLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Records one hit for {@code key}; throws 429 if more than {@code limitPerMinute} hits fall in the last minute. */
    public void check(String key, int limitPerMinute) {
        long now = clock.millis();
        Deque<Long> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() >= WINDOW_MILLIS) {
                q.pollFirst();
            }
            if (q.size() >= limitPerMinute) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                        "Too many attempts. Please wait a minute and try again.");
            }
            q.addLast(now);
        }
    }

    @Scheduled(fixedDelay = 300_000)
    public void evictIdleKeys() {
        long now = clock.millis();
        hits.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                Long last = e.getValue().peekLast();
                return last == null || now - last >= WINDOW_MILLIS;
            }
        });
    }
}
