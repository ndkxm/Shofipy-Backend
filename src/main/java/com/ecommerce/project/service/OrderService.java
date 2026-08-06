package com.ecommerce.project.service;

import com.ecommerce.project.entity.Order;
import com.ecommerce.project.entity.OrderStatus;
import com.ecommerce.project.dto.OrderDTO;
import com.ecommerce.project.dto.OrderResponse;
import com.ecommerce.project.dto.StripePaymentDTO;
import jakarta.transaction.Transactional;

import java.util.List;

public interface OrderService {
    public OrderDTO placeOrder(String email, String paymentMethod, String pgName,
                        String pgStatus, String pgResponseMessage, String pgPaymentId);

    @Transactional
    public Order createPendingStripeOrder(String email, StripePaymentDTO stripePaymentDTO);

    @Transactional
    public OrderDTO markOrderPaidFromStripe(Long orderId, String paymentIntentId, Long amountReceived, String currency,
                                     String paymentStatus, String responseMessage);

    @Transactional
    public OrderDTO cancelPendingOrder(Long orderId, String cancellationReason, String nextStatus);

    @Transactional
    public void expirePendingOrders();

    public OrderDTO getUserOrder(Long orderId, Long userId);

    public List<OrderDTO> getUserOrders(Long userId);



    public OrderResponse getAllOrder(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder, String keyword);

    @Transactional
    public OrderDTO updateOrderStatus(Long orderId, OrderStatus status);

}
