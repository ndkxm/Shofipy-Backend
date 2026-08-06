package com.ecommerce.project.dto;

import java.math.BigDecimal;

import lombok.Getter;

@Getter
public class CreateReviewRequest {
    private String content;
    private Double rating;
}
