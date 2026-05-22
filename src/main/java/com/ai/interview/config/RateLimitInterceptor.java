package com.ai.interview.config;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;

import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import lombok.extern.slf4j.Slf4j;

/**
 * Fixed-window in-memory rate-limiter keyed by client IP + request URI.
 * Only activates on endpoints annotated with @RateLimited.
 * Default: 20 requests per 1-minute window per IP per endpoint.
 */
@Slf4j
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final class Bucket {
        final AtomicInteger tokens = new AtomicInteger(0);
        Instant resetAt = Instant.now();

        void reset() {
            tokens.set(0);
            resetAt = Instant.now();
        }
    }

    private final ConcurrentHashMap<String, Bucket> store = new ConcurrentHashMap<>();
    private final Environment env;

    public RateLimitInterceptor(Environment env) {
        this.env = env;
    }

    private int capacity() {
        return env.getProperty("rate-limit.evaluate.capacity", Integer.class, 20);
    }

    private long windowSeconds() {
        int minutes = env.getProperty("rate-limit.evaluate.refill-period-minutes", Integer.class, 1);
        return minutes * 60L;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        if (!(handler instanceof HandlerMethod hm)) {
            return true;
        }
        if (hm.getMethodAnnotation(RateLimited.class) == null) {
            return true;   // not a rate-limited endpoint — passthrough
        }

        String key = rateLimitKey(request);
        Bucket bucket = store.computeIfAbsent(key, k -> new Bucket());
        Instant now = Instant.now();

        // Rotate the window if expired
        if (now.isAfter(bucket.resetAt)) {
            bucket.reset();
        }

        int newTokens = bucket.tokens.incrementAndGet();

        if (newTokens > capacity()) {
            long retryAfter = Math.max(1, bucket.resetAt.getEpochSecond() - now.getEpochSecond());
            log.warn("[RateLimit] IP={} uri={} blocked — Retry-After={}s  (tokens={} capacity={})",
                    request.getRemoteAddr(), request.getRequestURI(), retryAfter, newTokens, capacity());

            response.setContentType("application/json");
            response.setStatus(429);   // HTTP 429 Too Many Requests
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.getWriter().write("{\"error\":\"Too many requests. Try again later.\"}");
            return false;
        }

        return true;
    }

    private String rateLimitKey(HttpServletRequest request) {
        return request.getRemoteAddr() + ":" + request.getRequestURI();
    }
}
