package com.ecommerce.project.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * AnalyticsResponse
 */
@RequiredArgsConstructor
@Getter
@Setter
public class AnalyticsResponse {
    private Long totalProduct;
    private BigDecimal totalRevenue;
    private Long totalOrder;
    private Long newUsersToday;
    private Long newOrdersToday;
    private BigDecimal revenueToday;
    private Long pendingOrders;
    private Long lowStockProducts;

}
