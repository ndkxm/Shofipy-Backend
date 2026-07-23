package com.ecommerce.project.service;

import java.util.List;

import com.ecommerce.project.dto.OrderItemDTO;
import com.ecommerce.project.entity.OrderItem;

import jakarta.transaction.Transactional;

public interface OrderItemService {
    public void assignGameKey (OrderItem orderItem);
}
