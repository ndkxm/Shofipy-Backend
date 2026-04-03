package com.ecommerce.project.security.jwt;

import com.ecommerce.project.security.service.UserDetailsImp;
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
import java.util.Date;

@Component
public class JwtUtils {

    private static final Logger log = LoggerFactory.getLogger(JwtUtils.class);

    @Value("${spring.app.JwtExpirationMs}")
    private int JwtExpirationMs;

    @Value("${spring.app.JwtSecret}")
    private String JwtSecret;

    @Value("${spring.ecom.app.JwtCookiesName}")
    private String JwtCookies;

    // Get JWT Token from Header
    public String getJwtFromHeader(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        log.debug("Bearer Token: {}", bearerToken);
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    // Get JWT Token from Cookies
    public String getJwtFromCookies(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, JwtCookies);
        if(cookie != null) {
            return cookie.getValue();
        }
        return null;
    }

    // Generate Jwt
    public ResponseCookie generateJwtCookies(UserDetailsImp user) {
        String jwtToken = generateJwtTokenFromUsername(user);
        ResponseCookie cookie = ResponseCookie.from(JwtCookies, jwtToken).path("/api")
                .maxAge(24 * 60 * 60).httpOnly(true).secure(true).sameSite("None").build();
        return cookie;
    }

    // Generate Clean Cookies
    public ResponseCookie generateCleanCookies() {
        ResponseCookie cleanCookie = ResponseCookie.from(JwtCookies, null).path("/api").build();
        return cleanCookie;
    }

    public String generateJwtTokenFromUsername(UserDetailsImp userDetails) {
        String username = userDetails.getUsername();
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(new Date())
                .setExpiration(new Date((new Date().getTime() + JwtExpirationMs)))
                .signWith(key())
                .compact();
    }
    // Getting Username from JWT Token
    public String getUsernameFromJwtToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey((SecretKey) key())
                .build().parseClaimsJws(token)
                .getBody().getSubject();
    }
    // Generate Signing Key
    public Key key() {
        return Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(JwtSecret));
    }
    // Validate JWT Token
    public boolean validateJwtToken(String token) {
        try {
            Jwts.parserBuilder().setSigningKey((SecretKey) key())
                    .build().parseClaimsJws(token);
            return true;
        }
        catch(MalformedJwtException e) {
            log.error("Invalid JWT Token: {}", e.getMessage());
        }
        catch(ExpiredJwtException e) {
            log.error("Expired JWT Token: {}", e.getMessage());
        }
        catch(UnsupportedJwtException e) {
            log.error("Unsupported JWT Token: {}", e.getMessage());
        }
        catch(IllegalArgumentException e) {
            log.error("JWT claims string is empty: {}", e.getMessage());
        }
        return false;
    }
}

