package com.ecommerce.project.service;

import com.ecommerce.project.payload.OrderDTO;
import jakarta.transaction.Transactional;

public interface OrderService {
    @Transactional
    public OrderDTO placeOrder(String email, String paymentMethod, Long addressId, String pgName,
                        String pgStatus, String pgResponseMessage, String pgPaymentId);
}
