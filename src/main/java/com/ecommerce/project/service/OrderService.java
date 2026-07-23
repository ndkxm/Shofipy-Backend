package com.ecommerce.project.service;

import com.ecommerce.project.entity.Order;
import com.ecommerce.project.entity.OrderStatus;
import com.ecommerce.project.dto.OrderDTO;
import com.ecommerce.project.dto.OrderResponse;
import com.ecommerce.project.dto.StripePaymentDTO;
import jakarta.transaction.Transactional;

import java.util.List;

public interface OrderService {
    OrderDTO placeOrder(String email, String paymentMethod, String pgName,
                        String pgStatus, String pgResponseMessage, String pgPaymentId);

    @Transactional
    Order createPendingStripeOrder(String email, StripePaymentDTO stripePaymentDTO);

    @Transactional
    OrderDTO markOrderPaidFromStripe(Long orderId, String paymentIntentId, Long amountReceived, String currency,
                                     String paymentStatus, String responseMessage);

    @Transactional
    OrderDTO cancelPendingOrder(Long orderId, String cancellationReason, String nextStatus);

    @Transactional
    void expirePendingOrders();

    OrderDTO getUserOrder(Long orderId, Long userId);

    List<OrderDTO> getUserOrders(Long userId);

    @Transactional
    OrderDTO cancelUserOrder(Long orderId, Long userId, String paymentStatus, String paymentMessage);

    OrderResponse getAllOrder(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder, String keyword);

    @Transactional
    OrderDTO updateOrderStatus(Long orderId, OrderStatus status);
}
