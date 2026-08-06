package com.ecommerce.project.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import com.ecommerce.project.dto.AnalyticsResponse;
import com.ecommerce.project.dto.RevenueChartDTO;
import com.ecommerce.project.dto.projection.RevenueProjection;
import com.ecommerce.project.entity.OrderStatus;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.repository.OrderRepository;
import com.ecommerce.project.repository.ProductRepository;
import com.ecommerce.project.repository.UserRepository;
import com.ecommerce.project.service.AnalyticsService;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AnalyticsServiceImp implements AnalyticsService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public AnalyticsResponse getAnalytics() {

        LocalDate today = LocalDate.now();

        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        Long totalProduct = productRepository.count();
        Long totalOrder = orderRepository.count();
        BigDecimal totalRevenue = orderRepository.getTotalRevenue();
        Long newUsersToday = userRepository.countByCreatedAtBetween(start, end);
        Long newOrdersToday = orderRepository.countByOrderDateBetween(start, end);
        BigDecimal revenueToday = orderRepository.getTodayTotalRevenue(start, end);
        Long pendingOrders = orderRepository.countByOrderStatus(OrderStatus.PENDING_PAYMENT);
        Long lowStockProducts = productRepository.countByQuantityLessThan(10);

        if (totalRevenue == null)
            totalRevenue = BigDecimal.ZERO;

        if (revenueToday == null)
            revenueToday = BigDecimal.ZERO;

        AnalyticsResponse response = new AnalyticsResponse();

        response.setTotalOrder(totalOrder);
        response.setTotalProduct(totalProduct);
        response.setTotalRevenue(totalRevenue);
        response.setNewUsersToday(newUsersToday);
        response.setNewOrdersToday(newOrdersToday);
        response.setRevenueToday(revenueToday);
        response.setPendingOrders(pendingOrders);
        response.setLowStockProducts(lowStockProducts);

        return response;
    }

    @Override
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public RevenueChartDTO getRevenueForChart(LocalDate from, LocalDate to, String groupBy) {

        if (from == null) {
            from = LocalDate.now();
        }

        if (to == null) {
            to = LocalDate.now();
        }

        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();

        List<RevenueProjection> responseFromDB;

        switch (groupBy.toUpperCase()) {
            case "DAY":
                responseFromDB = orderRepository.getRevenueByDay(start, end);
                break;
            case "WEEK":
                responseFromDB = orderRepository.getRevenueByWeek(start, end);
                break;
            case "MONTH":
                responseFromDB = orderRepository.getRevenueByMonth(start, end);
                break;
            default:
                throw new APIException("Invalid groupBy");
        }

        List<String> labels = responseFromDB.stream().map(RevenueProjection::getLabel).toList();
        List<BigDecimal> revenue = responseFromDB.stream().map(RevenueProjection::getRevenue).toList();
        BigDecimal total = revenue.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        RevenueChartDTO revenueChartDTO = new RevenueChartDTO();
        revenueChartDTO.setLabel(labels);
        revenueChartDTO.setRevenue(revenue);
        revenueChartDTO.setTotalRevenue(total);
        revenueChartDTO.setGroupBy(groupBy);

        return revenueChartDTO;
    }

}
