package com.ecommerce.project.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateReviewResponse {
    private Long reviewId;
    private String content;
    private Long userId;
    private LocalDateTime reviewDate;
    private Double rating;
}
