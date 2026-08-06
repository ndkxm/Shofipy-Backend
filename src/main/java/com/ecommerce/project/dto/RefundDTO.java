package com.ecommerce.project.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RefundDTO {
    private Long refundId;
    private Long orderItemId;
    private Long orderId;
    private String productName;
    private String userEmail;
    private String username;
    private BigDecimal amount;
    private String reason;
    private String adminNote;
    private String status;
    private LocalDateTime refundDate;
    private String stripeRefundId;
}
