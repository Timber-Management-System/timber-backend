package lk.timbertrack.useraccess.fr01_authentication.service;

import lk.timbertrack.core.config.AppProperties;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import io.github.bucket4j.Bucket;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Limits sign-in attempts per IP address (default 10 per minute, 429 RATE_LIMITED). In memory: with more than
 * one server, each server counts on its own, which is fine for this size.
 */
@Component
public class LoginRateLimiter {

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final int perMinute;

    public LoginRateLimiter(AppProperties props) {
        this.perMinute = Math.max(1, props.security().loginAttemptsPerMinute());
    }

    public void check(String ip) {
        Bucket bucket = buckets.computeIfAbsent(ip == null ? "unknown" : ip, k -> Bucket.builder()
                .addLimit(limit -> limit.capacity(perMinute).refillGreedy(perMinute, Duration.ofMinutes(1)))
                .build());
        if (!bucket.tryConsume(1)) {
            throw new ApiException(PlatformErrorCode.RATE_LIMITED, "Too many sign-in attempts. Wait a minute and try again.");
        }
    }
}
