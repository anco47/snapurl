package com.snapurl.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Simple Sliding Window Rate Limiter
 */
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RateLimitInterceptor.class);

    private final Map<String, Queue<LocalDateTime>> requestLog = new ConcurrentHashMap<>();

    private static final int SHORTEN_LIMIT = 100;
    private static final int REDIRECT_LIMIT = 1000;
    private static final int WINDOW_SECONDS = 60;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String ip = getClientIP(request);
        String path = request.getRequestURI();

        int limit = path.startsWith("/api/shorten") ? SHORTEN_LIMIT : REDIRECT_LIMIT;

        if (isAllowed(ip, limit)) {
            return true;
        } else {
            log.warn("Rate limit exceeded: ip={}, path={}, limit={}/{}s", ip, path, limit, WINDOW_SECONDS);
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Too many requests. Please try again later.\"}");
            return false;
        }
    }

    private boolean isAllowed(String key, int limit) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowStart = now.minusSeconds(WINDOW_SECONDS);

        Queue<LocalDateTime> timestamps = requestLog.computeIfAbsent(key, k -> new ConcurrentLinkedQueue<>());

        // Remove expired timestamps
        timestamps.removeIf(timestamp -> timestamp.isBefore(windowStart));

        // Check if under limit
        if (timestamps.size() < limit) {
            timestamps.add(now);
            return true;
        }

        return false;
    }

    private String getClientIP(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null) {
            return request.getRemoteAddr();
        }
        return xfHeader.split(",")[0].trim();
    }
}
