package com.ecommerce.project.service.impl;

import com.ecommerce.project.security.jwt.JwtUtils;
import java.time.Duration;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.data.redis.RedisProperties.Lettuce.Cluster.Refresh;
import org.springframework.stereotype.Service;

import com.ecommerce.project.entity.RefreshToken;
import com.ecommerce.project.entity.User;
import com.ecommerce.project.exception.InvalidRefreshTokenException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.repository.RefreshTokenRepository;
import com.ecommerce.project.service.RefreshTokenService;

import jakarta.validation.Valid;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Service
@Getter
@Setter
@RequiredArgsConstructor
public class RefreshTokenServiceImp implements RefreshTokenService {

    private final JwtUtils jwtUtils;

    @Value("${spring.jwt.refresh.expiration}")
    private long refreshTokenDurationMs;

    private final RefreshTokenRepository refreshTokenRepository;

    @Override
    public RefreshToken createRefreshToken(User user, String token) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setCreatedAt(LocalDateTime.now());
        refreshToken.setExpiryDate(LocalDateTime.now().plus(Duration.ofMillis(refreshTokenDurationMs)));
        refreshToken.setToken(token);
        refreshToken.setRevoked(false);

        refreshTokenRepository.save(refreshToken);

        return refreshToken;
    }

    @Override
    public RefreshToken verifyRefreshToken(String token) {
        if (!jwtUtils.validateRefreshToken(token)) {
            throw new InvalidRefreshTokenException("Invalid Refresh Token!");
        }

        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Refresh Token", "refreshToken", token));

        if (refreshToken.isRevoked()) {
            throw new InvalidRefreshTokenException("Refresh Token is revoked");
        }
        return refreshToken;
    }

    @Override
    public void revokeRefreshToken(String token) {
        refreshTokenRepository.findByToken(token)
                .ifPresent(rt -> {
                    rt.setRevoked(true);
                    refreshTokenRepository.save(rt);
                });
    }

}
