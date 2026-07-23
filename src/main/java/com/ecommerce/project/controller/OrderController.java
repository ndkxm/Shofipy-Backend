package com.ecommerce.project.controller;

import com.ecommerce.project.entity.OrderStatus;
import com.ecommerce.project.dto.APIResponse;
import com.ecommerce.project.dto.OrderDTO;
import com.ecommerce.project.dto.OrderRequest;
import com.ecommerce.project.dto.OrderResponse;
import com.ecommerce.project.dto.StripeCheckoutResponseDTO;
import com.ecommerce.project.dto.StripePaymentDTO;
import com.ecommerce.project.service.OrderService;
import com.ecommerce.project.service.StripeService;
import com.ecommerce.project.util.AuthUtils;
import com.stripe.exception.StripeException;
import com.stripe.model.Refund;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.ecommerce.project.config.AppConstant.PAGE_NUMBER;
import static com.ecommerce.project.config.AppConstant.PAGE_SIZE;
import static com.ecommerce.project.config.AppConstant.SORT_ORDER;
import static com.ecommerce.project.config.AppConstant.SORT_ORDERS_BY;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class OrderController {
    private final OrderService orderService;

    private final AuthUtils authUtils;

    private final StripeService stripeService;

    @PostMapping("/order/users/payments/{paymentMethod}")
    @Operation(description = "Make an order")
    public ResponseEntity<OrderDTO> orderProducts(@PathVariable String paymentMethod,
            @RequestBody OrderRequest orderRequest) {
        String email = authUtils.loggedInUserEmail();
        OrderDTO order = orderService.placeOrder(
                email,
                paymentMethod,
                orderRequest.getPgName(),
                orderRequest.getPgStatus(),
                orderRequest.getPgResponseMessage(),
                orderRequest.getPgPaymentId());
        return new ResponseEntity<>(order, HttpStatus.OK);
    }

    @PostMapping("/order/stripe-client-secret")
    public ResponseEntity<StripeCheckoutResponseDTO> createClientSecret(@RequestBody StripePaymentDTO stripePaymentDTO)
            throws StripeException {
        StripeCheckoutResponseDTO checkoutResponse = stripeService.paymentIntent(stripePaymentDTO);
        return new ResponseEntity<>(checkoutResponse, HttpStatus.CREATED);
    }

    @GetMapping("/order/users/{orderId}")
    public ResponseEntity<OrderDTO> getUserOrder(@PathVariable Long orderId) {
        Long userId = authUtils.loggedInUserId();
        return ResponseEntity.ok(orderService.getUserOrder(orderId, userId));
    }

    @GetMapping("/order/users")
    public ResponseEntity<List<OrderDTO>> getUserOrders() {
        Long userId = authUtils.loggedInUserId();
        return ResponseEntity.ok(orderService.getUserOrders(userId));
    }

    @PatchMapping("/order/users/{orderId}/cancel")
    public ResponseEntity<OrderDTO> cancelUserOrder(@PathVariable Long orderId) throws StripeException {
        Long userId = authUtils.loggedInUserId();
        OrderDTO order = orderService.getUserOrder(orderId, userId);
        if (order.getPayment() != null
                && "stripe".equalsIgnoreCase(order.getPayment().getPgName())
                && order.getPayment().getPgPaymentId() != null) {
            long refundAmount = (order.getTotalAmount() == null ? 0L
                    : order.getTotalAmount()
                            .multiply(BigDecimal.valueOf(100))
                            .longValue());
            Refund refund = stripeService.refundPaymentIntent(order.getPayment().getPgPaymentId(), refundAmount,
                    orderId);
            String refundStatus = refund.getStatus() == null ? "PENDING" : refund.getStatus().toUpperCase();
            String refundMessage = "Stripe refund " + refundStatus.toLowerCase() + ".";
            return ResponseEntity.ok(orderService.cancelUserOrder(orderId, userId, refundStatus, refundMessage));
        }
        return ResponseEntity.ok(orderService.cancelUserOrder(orderId, userId, "CANCELLED", "Cancelled by customer."));
    }

    @GetMapping("/admin/orders")
    public ResponseEntity<OrderResponse> getAllOrder(
            @RequestParam(name = "pageNumber", defaultValue = PAGE_NUMBER, required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = PAGE_SIZE, required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = SORT_ORDERS_BY) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = SORT_ORDER) String sortOrder,
            @RequestParam(name = "keyword", required = false) String keyword) {
        OrderResponse response = orderService.getAllOrder(pageNumber, pageSize, sortBy, sortOrder, keyword);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/stripe/webhook")
    public ResponseEntity<APIResponse> handleStripeWebhook(
            @RequestHeader(value = "Stripe-Signature", required = false) String signatureHeader,
            @RequestBody String payload) throws StripeException {
        stripeService.handleWebhook(payload, signatureHeader);
        return ResponseEntity.ok(new APIResponse("Webhook processed", true));
    }

    @PatchMapping("/admin/orders/{orderId}/status")
    public ResponseEntity<OrderDTO> updateOrderStatus(@PathVariable Long orderId, @RequestParam OrderStatus status) {
        OrderDTO response = orderService.updateOrderStatus(orderId, status);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/admin/user/history")
    public ResponseEntity<List<OrderDTO>> getUserOrderHistory(@RequestParam Long userId) {
        List<OrderDTO> response = orderService.getUserOrders(userId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
