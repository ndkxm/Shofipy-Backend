package com.ecommerce.project.service;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import java.time.LocalDateTime;

import com.ecommerce.project.repository.ResetTokenRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class TokenCleanup {

    private final ResetTokenRepository resetTokenRepository;

    @Scheduled(fixedRate = 3_600_000)
    @Transactional
    public void clearExpiredTokens() {
        resetTokenRepository.deleteAllByExpiresAtBefore(LocalDateTime.now());
    }
}