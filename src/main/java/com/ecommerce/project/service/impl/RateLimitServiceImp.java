package com.ecommerce.project.service.impl;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.springframework.stereotype.Service;

import com.ecommerce.project.service.RateLimitService;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RateLimitServiceImp implements RateLimitService {
        private final ProxyManager<String> proxyManager;

        private static final Supplier<BucketConfiguration> AUTH_CONFIG = () -> BucketConfiguration.builder()
                        .addLimit(Bandwidth.builder()
                                        .capacity(10).refillIntervally(10, Duration.ofMinutes(5)).build())
                        .build();

        private static final Supplier<BucketConfiguration> PAYMENT_CONFIG = () -> BucketConfiguration.builder()
                        .addLimit(Bandwidth.builder()
                                        .capacity(10)
                                        .refillIntervally(10, Duration.ofHours(1))
                                        .build())
                        .build();

        private static final Supplier<BucketConfiguration> PUBLIC_READ_CONFIG = () -> BucketConfiguration.builder()
                        .addLimit(Bandwidth.builder()
                                        .capacity(60)
                                        .refillIntervally(60, Duration.ofMinutes(1))
                                        .build())
                        .build();

        private static final Supplier<BucketConfiguration> USER_ACTION_CONFIG = () -> BucketConfiguration.builder()
                        .addLimit(Bandwidth.builder()
                                        .capacity(20)
                                        .refillIntervally(20, Duration.ofMinutes(1))
                                        .build())
                        .build();

        // ── Public methods ────────────────────────────────────────────
        @Override
        public boolean tryConsumeAuth(String ip) {
                return tryConsume("rl:auth:ip:" + ip, AUTH_CONFIG);
        }

        @Override
        public boolean tryConsumePayment(Long userId) {
                return tryConsume("rl:payment:user:" + userId, PAYMENT_CONFIG);
        }

        @Override
        public boolean tryConsumePublicRead(String ip) {
                return tryConsume("rl:public:ip:" + ip, PUBLIC_READ_CONFIG);
        }

        @Override
        public boolean tryConsumeUserAction(Long userId) {
                return tryConsume("rl:action:user:" + userId, USER_ACTION_CONFIG);
        }

        // ── Helper ────────────────────────────────────────────────────
        private boolean tryConsume(String key, Supplier<BucketConfiguration> config) {
                return proxyManager.builder()
                                .build(key, config)
                                .tryConsume(1);
        }
}
