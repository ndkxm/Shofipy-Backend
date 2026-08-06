package com.ecommerce.project.service;

public interface RateLimitService {
    public boolean tryConsumeAuth(String ip);

    public boolean tryConsumePayment(Long userId);

    public boolean tryConsumePublicRead(String ip);

    public boolean tryConsumeUserAction(Long userId);
}
