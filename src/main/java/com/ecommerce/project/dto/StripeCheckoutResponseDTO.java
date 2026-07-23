package com.ecommerce.project.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class StripeCheckoutResponseDTO {
    private Long orderId;
    private String clientSecret;
}
