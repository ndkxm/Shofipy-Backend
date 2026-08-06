package com.ecommerce.project.dto;

import com.ecommerce.project.entity.OrderStatus;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderDTO {
    private Long orderId;
    private UserSummaryDTO user;   // DTO thay vì entity để tránh circular reference
    private List<OrderItemDTO> orderItems;
    private LocalDateTime orderDate;
    private PaymentDTO payment;
    private BigDecimal totalAmount;
    private String currency;
    private LocalDateTime expiresAt;
    private OrderStatus orderStatus;
}
