package com.ecommerce.project.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.project.dto.AnalyticsResponse;
import com.ecommerce.project.dto.ProductDTO;
import com.ecommerce.project.dto.ProductResponse;
import com.ecommerce.project.dto.RevenueChartDTO;
import com.ecommerce.project.dto.TopProductResponse;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.service.AnalyticsService;
import com.ecommerce.project.service.ProductService;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;


@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    private final ProductService productService;

    @GetMapping("/admin/analytics/dashboard")
    public ResponseEntity<AnalyticsResponse> getAnalytics() {
        AnalyticsResponse analyticsResponse = analyticsService.getAnalytics();
        return new ResponseEntity<>(analyticsResponse, HttpStatus.OK);
    }

    @GetMapping("/admin/analytics/revenue/chart")
    public ResponseEntity<RevenueChartDTO> getRevenueForChart(
        @RequestParam LocalDate from,
        @RequestParam LocalDate to,
        @RequestParam(defaultValue = "DAY") String groupBy
    ) {
        RevenueChartDTO revenueChartResponse = analyticsService.getRevenueForChart(from, to, groupBy);
        return new ResponseEntity<>(revenueChartResponse, HttpStatus.OK);
    }

    @GetMapping("/admin/analytics/top-product")
    public ResponseEntity<List<TopProductResponse>> getTopProduct(@RequestParam (defaultValue = "10") String limit) {
        List<TopProductResponse> response = productService.getTopProduct(Integer.parseInt(limit));
        if(response.size() == 0) {
            throw new APIException("No product found!");
        }
        return new ResponseEntity<>(response, HttpStatus.OK);
    }    
}
