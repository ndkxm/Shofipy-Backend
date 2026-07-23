package com.ecommerce.project.service;

import com.ecommerce.project.dto.StripeCheckoutResponseDTO;
import com.ecommerce.project.dto.StripePaymentDTO;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;

public interface StripeService {
    StripeCheckoutResponseDTO paymentIntent(StripePaymentDTO stripePaymentDTO) throws StripeException;
    Refund refundPaymentIntent(String paymentIntentId, Long amount, Long orderId) throws StripeException;
    void handleWebhook(String payload, String signatureHeader) throws StripeException;
}
