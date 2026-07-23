package com.ecommerce.project.dto;

import lombok.Data;

@Data
public class StripePaymentDTO {
    private String currency;
    private String paymentMethod;
    private String email;
}
