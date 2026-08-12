package com.ecommerce.project.security.rate_limit;

import java.io.IOException;

import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.ecommerce.project.security.service.UserDetailsImp;
import com.ecommerce.project.service.RateLimitService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@Order(2)
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {
    private final RateLimitService rateLimitService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();

        if ("OPTIONS".equalsIgnoreCase(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        String ip = extractClientIp(request);
        boolean allowed;

        if (isAuthEndpoint(path)) {
            allowed = rateLimitService.tryConsumeAuth(ip);
        } else if (isPaymentEndpoint(path, method)) {
            Long userId = extractUserId();
            allowed = (userId != null)
                    ? rateLimitService.tryConsumePayment(userId)
                    : rateLimitService.tryConsumeAuth(ip);
        } else if (isPublicReadEndpoint(path, method)) {
            allowed = rateLimitService.tryConsumePublicRead(ip);
        } else if (isUserActionEndpoint(path, method)) {
            Long userId = extractUserId();
            allowed = (userId != null)
                    ? rateLimitService.tryConsumeUserAction(userId)
                    : rateLimitService.tryConsumePublicRead(ip);
        } else {
            allowed = true;
        }

        if (!allowed) {
            response.setStatus(429);
            response.setContentType("application/json;charset=UTF-8");
            response.setHeader("Retry-After", "60");
            response.getWriter().write(
                    "{\"status\":429,\"error\":\"Too Many Requests\"," +
                            "\"message\":\"Bạn đã gửi quá nhiều yêu cầu. Vui lòng thử lại sau.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isAuthEndpoint(String path) {
        return path.startsWith("/api/auth/login") || path.startsWith("/api/auth/register");
    }

    private boolean isPaymentEndpoint(String path, String method) {
        return path.equals("/api/order/stripe-client-secret") ||
                (path.matches("/api/order/users/payments/.+") && "POST".equals(method));
    }

    private boolean isPublicReadEndpoint(String path, String method) {
        return path.startsWith("/api/public/") && "GET".equals(method);
    }

    private boolean isUserActionEndpoint(String path, String method) {
        return path.startsWith("/api/cart/") ||
                path.startsWith("/api/carts/") ||
                path.contains("/request-refund") ||
                path.contains("/reveal-key") ||
                (path.matches("/api/user/\\d+/.*") &&
                        ("PUT".equals(method) || "PATCH".equals(method)));
    }

    // ── Helpers ───────────────────────────────────────────────────
    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private Long extractUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserDetailsImp userDetails) {
            return userDetails.getId();
        }
        return null;
    }
}
