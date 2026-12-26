package in.eduintern.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitAndLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitAndLoggingFilter.class);
    private static final long WINDOW_MS = 60_000L;
    private static final int AUTH_LIMIT_PER_MIN = 40;
    private static final int API_LIMIT_PER_MIN = 240;

    private record WindowCounter(long windowStart, AtomicInteger count) {}
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        long start = System.currentTimeMillis();
        String uri = request.getRequestURI();

        if (uri.startsWith("/api/")) {
            String clientIp = extractClientIp(request);
            boolean isAuth = uri.startsWith("/api/auth/") || uri.startsWith("/api/certificates/verify/");
            int limit = isAuth ? AUTH_LIMIT_PER_MIN : API_LIMIT_PER_MIN;
            String key = clientIp + (isAuth ? ":auth" : ":api");
            if (isRateLimited(key, limit)) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json");
                response.getWriter().write("{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded. Please wait a minute and try again.\",\"timestamp\":\"" + Instant.now() + "\"}");
                return;
            }
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            if (uri.startsWith("/api/")) {
                long duration = System.currentTimeMillis() - start;
                log.info("{} {} -> {} ({}ms)", request.getMethod(), uri, response.getStatus(), duration);
            }
        }
    }

    private boolean isRateLimited(String key, int limit) {
        long now = System.currentTimeMillis();
        WindowCounter current = counters.compute(key, (k, existing) -> {
            if (existing == null || now - existing.windowStart > WINDOW_MS) {
                return new WindowCounter(now, new AtomicInteger(1));
            }
            existing.count.incrementAndGet();
            return existing;
        });
        if (counters.size() > 5000) {
            counters.entrySet().removeIf(e -> now - e.getValue().windowStart > WINDOW_MS * 2);
        }
        return current.count.get() > limit;
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
