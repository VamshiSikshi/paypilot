package com.paypilot.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_SECONDS = 60L;
    private static final int AUTH_LIMIT_PER_MIN = 20;
    private static final int SYNC_LIMIT_PER_MIN = 15;
    private static final int AI_LIMIT_PER_MIN = 30;

    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !(path.startsWith("/api/v1/auth/login")
                || path.startsWith("/api/v1/payments/sync")
                || path.startsWith("/api/v1/ai/"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        int limit = resolveLimit(path);
        String clientIp = resolveClientIp(request);
        String bucket = path.startsWith("/api/v1/auth/") ? "auth"
                : path.startsWith("/api/v1/payments/sync") ? "sync" : "ai";
        String key = bucket + ":" + clientIp;

        long now = Instant.now().getEpochSecond();
        WindowCounter counter = counters.compute(key, (k, existing) -> {
            if (existing == null || now - existing.windowStartEpoch >= WINDOW_SECONDS) {
                return new WindowCounter(now, 1);
            }
            existing.count++;
            return existing;
        });

        if (counter.count > limit) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", String.valueOf(WINDOW_SECONDS));
            response.getWriter().write("{\"message\":\"Too many requests. Please try again shortly.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private int resolveLimit(String path) {
        if (path.startsWith("/api/v1/auth/login")) {
            return AUTH_LIMIT_PER_MIN;
        }
        if (path.startsWith("/api/v1/payments/sync")) {
            return SYNC_LIMIT_PER_MIN;
        }
        return AI_LIMIT_PER_MIN;
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static final class WindowCounter {
        private final long windowStartEpoch;
        private int count;

        private WindowCounter(long windowStartEpoch, int count) {
            this.windowStartEpoch = windowStartEpoch;
            this.count = count;
        }
    }
}