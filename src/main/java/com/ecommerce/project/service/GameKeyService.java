package com.ecommerce.project.service;

import com.ecommerce.project.entity.GameKey;

public interface GameKeyService {
    public GameKey getAvailableGameKey(Long productId);
}
