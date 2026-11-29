package com.ecommerce.project.service.impl;

import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.entity.Order;
import com.ecommerce.project.dto.StripePaymentDTO;
import com.ecommerce.project.dto.StripeCheckoutResponseDTO;
import com.ecommerce.project.repository.PaymentRepository;
import com.ecommerce.project.util.AuthUtils;
import com.ecommerce.project.service.OrderService;
import com.ecommerce.project.service.StripeService;
import com.stripe.Stripe;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.net.RequestOptions;
import com.stripe.net.Webhook;

import lombok.extern.slf4j.Slf4j;
import com.stripe.param.RefundCreateParams;
import com.stripe.param.PaymentIntentCreateParams;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class StripeServiceImp implements StripeService {
    private final OrderService orderService;
    private final PaymentRepository paymentRepository;
    private final AuthUtils authUtils;
    private final String webhookSecret;

    public StripeServiceImp(
            @Value("${stripe.secret.key}") String stripeSecretKey,
            @Value("${stripe.webhook.secret:}") String webhookSecret,
            OrderService orderService,
            PaymentRepository paymentRepository,
            AuthUtils authUtils) {
        Stripe.apiKey = stripeSecretKey;
        this.webhookSecret = webhookSecret;
        this.orderService = orderService;
        this.paymentRepository = paymentRepository;
        this.authUtils = authUtils;
    }

    @Override
    public StripeCheckoutResponseDTO paymentIntent(StripePaymentDTO stripePaymentDTO) throws StripeException {
        Order order = orderService.createPendingStripeOrder(authUtils.loggedInUserEmail(), stripePaymentDTO);
        // Convert to cents using BigDecimal to avoid floating-point errors
        long amount = order.getTotalAmount()
                .multiply(java.math.BigDecimal.valueOf(100))
                .setScale(0, java.math.RoundingMode.HALF_UP)
                .longValueExact();
        try {
            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(amount)
                    .setCurrency(order.getCurrency())
                    .putMetadata("orderId", order.getOrderId().toString())
                    .putMetadata("email", order.getUser().getEmail())
                    .setAutomaticPaymentMethods(
                            PaymentIntentCreateParams.AutomaticPaymentMethods
                                    .builder()
                                    .setEnabled(true)
                                    .setAllowRedirects(
                                            PaymentIntentCreateParams.AutomaticPaymentMethods.AllowRedirects.NEVER)
                                    .build())
                    .build();
            PaymentIntent paymentIntent = PaymentIntent.create(params);
            order.getPayment().setPgPaymentId(paymentIntent.getId());
            order.getPayment().setPgStatus(paymentIntent.getStatus());
            order.getPayment().setPgResponseMessage("Pending Stripe confirmation.");
            paymentRepository.save(order.getPayment());
            return new StripeCheckoutResponseDTO(order.getOrderId(), paymentIntent.getClientSecret());
        } catch (StripeException e) {
            orderService.cancelPendingOrder(order.getOrderId(), "Stripe payment initialization failed.",
                    "PAYMENT_FAILED");
            throw e;
        }
    }

    @Override
    public Refund refundPaymentIntent(String paymentIntentId, Long amount, Long orderItemId) throws StripeException {
        RefundCreateParams.Builder builder = RefundCreateParams.builder()
                .setPaymentIntent(paymentIntentId)
                .putMetadata("orderItemId", String.valueOf(orderItemId));

        if (amount != null && amount > 0) {
            builder.setAmount(amount);
        }

        // Idempotency key: a double-clicked "Approve" can never refund the same item twice.
        return Refund.create(builder.build(),
                RequestOptions.builder().setIdempotencyKey("refund-item-" + orderItemId).build());
    }

    @Override
    public void handleWebhook(String payload, String signatureHeader) throws StripeException {
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new APIException("Missing Stripe webhook signature.");
        }
        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw new APIException("Stripe webhook secret is not configured.");
        }

        Event event;
        try {
            event = Webhook.constructEvent(payload, signatureHeader, webhookSecret);
        } catch (SignatureVerificationException e) {
            throw new APIException("Invalid Stripe webhook signature.");
        }

        // Bỏ qua mọi event không phải payment_intent để tránh ClassCastException
        // (Stripe còn gửi charge.succeeded, charge.updated, v.v. song song)
        if (!event.getType().startsWith("payment_intent.")) {
            return;
        }

        PaymentIntent paymentIntent = event.getDataObjectDeserializer()
                .getObject()
                .filter(obj -> obj instanceof PaymentIntent)
                .map(obj -> (PaymentIntent) obj)
                .orElseThrow(() -> new APIException("Stripe webhook payload did not include a payment intent."));

        String orderIdValue = paymentIntent.getMetadata().get("orderId");
        if (orderIdValue == null) {
            return;
        }

        Long orderId = Long.parseLong(orderIdValue);
        switch (event.getType()) {
            case "payment_intent.succeeded" -> {
                try {
                    orderService.markOrderPaidFromStripe(
                            orderId,
                            paymentIntent.getId(),
                            paymentIntent.getAmountReceived(),
                            paymentIntent.getCurrency(),
                            paymentIntent.getStatus(),
                            "Stripe webhook confirmed payment.");
                } catch (RuntimeException e) {
                    // Money was taken but we can't fulfil the order (expired/cancelled, amount mismatch,
                    // out of keys...). The DB changes were rolled back, so give the money back.
                    log.error("Auto-refunding PaymentIntent {} for order {}: {}",
                            paymentIntent.getId(), orderId, e.getMessage());
                    Refund.create(RefundCreateParams.builder()
                                    .setPaymentIntent(paymentIntent.getId())
                                    .putMetadata("orderId", orderIdValue)
                                    .putMetadata("reason", "auto-refund: order could not be fulfilled")
                                    .build(),
                            RequestOptions.builder().setIdempotencyKey("auto-refund-" + paymentIntent.getId()).build());
                }
            }
            case "payment_intent.payment_failed", "payment_intent.canceled" ->
                orderService.cancelPendingOrder(orderId, "Stripe reported that payment did not complete.",
                        "PAYMENT_FAILED");
            default -> {
            }
        }
    }
}
