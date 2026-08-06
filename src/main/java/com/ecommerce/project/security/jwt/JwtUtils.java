package com.ecommerce.project.security.jwt;

import com.ecommerce.project.security.service.UserDetailsImp;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import javax.crypto.SecretKey;
import java.security.Key;
import java.time.Duration;
import java.util.Date;

@Component
public class JwtUtils {

    private static final Logger log = LoggerFactory.getLogger(JwtUtils.class);

    @Value("${spring.jwt.access.expiration}")
    private int JwtAccessExpiration;

    @Value("${spring.jwt.refresh.expiration}")
    private int JwtRefreshExpiration;

    @Value("${spring.jwt.access.secret}")
    private String JwtAccessSecret;

    @Value("${spring.jwt.refresh.secret}")
    private String JwtRefreshSecret;

    @Value("${spring.ecom.app.JwtCookiesName}")
    private String JwtCookies;

    @Value("${spring.ecom.app.JwtCookiesSecure:false}")
    private boolean jwtCookiesSecure;

    private String generateToken(
            UserDetailsImp user,
            Key key,
            long expiration,
            String type) {
        return Jwts.builder()
                .setSubject(user.getId().toString())
                .claim("type", type)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key)
                .compact();
    }

    public String generateAccessToken(UserDetailsImp user) {
        return generateToken(
                user,
                accessKey(),
                JwtAccessExpiration,
                "access");
    }

    public String generateRefreshToken(UserDetailsImp user) {
        return generateToken(
                user,
                refreshKey(),
                JwtRefreshExpiration,
                "refresh");
    }

    public ResponseCookie generateRefreshTokenCookie(String token) {
        ResponseCookie cookie = ResponseCookie.from(JwtCookies, token).path("/api")
                .maxAge(Duration.ofMillis(JwtRefreshExpiration)).httpOnly(true).secure(jwtCookiesSecure)
                .sameSite(jwtCookiesSecure ? "None" : "Lax").build();
        return cookie;
    }

    // Get JWT Token from Header
    public String getJwtFromHeader(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        log.debug("Bearer Token: {}", bearerToken);
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    public String getRefreshTokenFromCookie(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, JwtCookies);
        String refreshToken = (cookie != null) ? cookie.getValue() : null;
        return refreshToken;
    }

    // Get JWT Token from Cookies
    public String getRefreshTokenFromCookies(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, JwtCookies);
        if (cookie != null) {
            return cookie.getValue();
        }
        return null;
    }

    // Generate Clean Cookies
    public ResponseCookie generateCleanCookies() {
        ResponseCookie cleanCookie = ResponseCookie.from(JwtCookies, null).path("/api").build();
        return cleanCookie;
    }

    public Long getUserIdFromAccessToken(String token) {
        return Long.parseLong(
                parseClaims(token, accessKey())
                        .getSubject());
    }

    public Long getUserIdFromRefreshToken(String token) {
        return Long.parseLong(
                parseClaims(token, refreshKey())
                        .getSubject());
    }

    // Generate Signing Key
    private Key accessKey() {
        return Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(JwtAccessSecret));
    }

    private Key refreshKey() {
        return Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(JwtRefreshSecret));
    }

    private Claims parseClaims(String token, Key key) {

        return Jwts.parserBuilder()
                .setSigningKey((SecretKey) key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public Claims getAccessClaims(String token) {
        return parseClaims(token, accessKey());
    }

    public Claims getRefreshClaims(String token) {
        return parseClaims(token, refreshKey());
    }

    // Validate JWT Token
    public boolean validateAccessToken(String token) {
        try {

            String type = parseClaims(token, accessKey())
                    .get("type", String.class);

            return "access".equals(type);
        } catch (MalformedJwtException e) {
            log.error("Invalid JWT Token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            log.error("Expired JWT Token: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.error("Unsupported JWT Token: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.error("JWT claims string is empty: {}", e.getMessage());
        }
        return false;
    }

    public boolean validateRefreshToken(String token) {
        try {

            String type = parseClaims(token, refreshKey())
                    .get("type", String.class);

            return "refresh".equals(type);
        } catch (MalformedJwtException e) {
            log.error("Invalid JWT Token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            log.error("Expired JWT Token: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.error("Unsupported JWT Token: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.error("JWT claims string is empty: {}", e.getMessage());
        }
        return false;
    }
}
