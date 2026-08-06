package com.ecommerce.project.service;

import java.time.LocalDate;

import com.ecommerce.project.dto.AnalyticsResponse;
import com.ecommerce.project.dto.RevenueChartDTO;

/**
 * AnalyticsService
 */
public interface AnalyticsService {
    AnalyticsResponse getAnalytics();

    RevenueChartDTO getRevenueForChart(LocalDate from, LocalDate to, String groupBy);
}
