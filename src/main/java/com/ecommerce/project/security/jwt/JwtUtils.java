package com.ecommerce.project.security.jwt;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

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

    // Get JWT Token from Header
    public String getJwtFromHeader(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        log.debug("Bearer Token: {}", bearerToken);
        if (bearerToken != null || bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
    // Generate JWT Token From Username
    public String generateJwtTokenFromUsername(UserDetails userDetails) {
        String username = userDetails.getUsername();
        return Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date((new Date().getTime() + JwtExpirationMs)))
                .signWith(key())
                .compact();
    }
    // Getting Username from JWT Token
    public String getUsernameFromJwtToken(String token) {
        return Jwts.parser()
                .verifyWith((SecretKey) key())
                .build().parseSignedClaims(token)
                .getPayload().getSubject();
    }
    // Generate Signing Key
    public Key key() {
        return Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(JwtSecret));
    }
    // Validate JWT Token
    public boolean validateJwtToken(String token) {
        try {
            Jwts.parser().verifyWith((SecretKey) key())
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

