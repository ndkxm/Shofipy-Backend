package com.ecommerce.project.service.impl;

import com.ecommerce.project.repository.OrderRepository;
import java.util.List;

import org.springframework.stereotype.Service;

import com.ecommerce.project.dto.OrderItemDTO;
import com.ecommerce.project.entity.GameKey;
import com.ecommerce.project.entity.GameKeyStatus;
import com.ecommerce.project.entity.OrderItem;
import com.ecommerce.project.repository.GameKeyRepository;
import com.ecommerce.project.repository.OrderItemRepository;
import com.ecommerce.project.service.OrderItemService;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderItemServiceImp implements OrderItemService {

    private final OrderRepository orderRepository;

    private final GameKeyServiceImp gameKeyServiceImp;

    private final OrderItemRepository orderItemRepository;

    private final GameKeyRepository gameKeyRepository;

    @Override
    public void assignGameKey(OrderItem orderItem) {
        GameKey gameKey = gameKeyServiceImp.getAvailableGameKey(orderItem.getProduct().getProductId());

        System.out.println("Fetched id = " + gameKey.getGameKeyId());

        orderItem.setGameKey(gameKey);

        System.out.println("Before save id = " + gameKey.getGameKeyId());

        gameKey.setStatus(GameKeyStatus.SOLD);

        gameKeyRepository.save(gameKey);

        System.out.println("After save id = " + gameKey.getGameKeyId());
        orderItemRepository.save(orderItem);
    }
}
