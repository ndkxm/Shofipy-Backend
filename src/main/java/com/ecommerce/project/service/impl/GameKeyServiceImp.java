package com.ecommerce.project.service.impl;

import org.springframework.stereotype.Service;

import com.ecommerce.project.entity.GameKey;
import com.ecommerce.project.entity.GameKeyStatus;
import com.ecommerce.project.repository.GameKeyRepository;
import com.ecommerce.project.service.GameKeyService;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Service
@Getter
@Setter
@RequiredArgsConstructor
public class GameKeyServiceImp implements GameKeyService{

    private final GameKeyRepository gameKeyRepository;

    @Override
    public GameKey getAvailableGameKey(Long productId) {
        GameKey gameKey = gameKeyRepository.findFirstByStatusdAndProductId("AVAILABLE", productId);
        return gameKey;
    }
    
}
