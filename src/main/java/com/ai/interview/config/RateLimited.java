package com.ai.interview.config;

import java.lang.annotation.*;

/**
 * Marks an endpoint as subject to the fixed-window rate limiter
 * defined in {@link RateLimitInterceptor}.
 * Scope: per IP + per URI path.
 * Apply to controller handler methods.
 *
 * Example:
 *   @RateLimited
 *   @PostMapping("/evaluate")
 *   public InterviewResult evaluate(...) { ... }
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimited {
}
