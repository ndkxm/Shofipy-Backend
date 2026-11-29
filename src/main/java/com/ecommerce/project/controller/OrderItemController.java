package com.ecommerce.project.controller;

import java.math.BigDecimal;
import java.util.List;

import org.apache.coyote.BadRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.project.dto.MessageResponse;
import com.ecommerce.project.dto.OrderDTO;
import com.ecommerce.project.dto.OrderItemDTO;
import com.ecommerce.project.dto.RefundAccept;
import com.ecommerce.project.dto.RefundDTO;
import com.ecommerce.project.dto.RefundRequest;
import com.ecommerce.project.entity.OrderItem;
import com.ecommerce.project.entity.RefundStatus;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.service.OrderItemService;
import com.ecommerce.project.service.OrderService;
import com.ecommerce.project.service.StripeService;
import com.ecommerce.project.util.AuthUtils;
import com.stripe.exception.InvalidRequestException;
import com.stripe.exception.StripeException;
import com.stripe.model.Refund;

import org.springframework.web.bind.annotation.RequestBody;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class OrderItemController {

    private final OrderItemService orderItemService;

    private final OrderService orderService;

    private final StripeService stripeService;

    private final AuthUtils authUtils;

    // Under /api/admin/** so the URL rule blocks non-admins BEFORE Stripe is called.
    @PatchMapping("/admin/orders/items/{orderItemId}/accept-refund")
    public ResponseEntity<OrderItemDTO> refundUserOrder(@PathVariable Long orderItemId, @RequestBody RefundAccept refundAccept)
            throws StripeException {
        // Step 1 (own transaction): PENDING -> PROCESSING. A concurrent reject now fails.
        OrderItem orderItem = orderItemService.startRefund(orderItemId);
        long refundAmount = (orderItem.getOrderedProductPrice() == null ? 0L
                : orderItem.getOrderedProductPrice()
                        .multiply(BigDecimal.valueOf(100))
                        .longValue());
        // Step 2: Stripe call, outside any DB transaction.
        Refund stripeRefund;
        try {
            stripeRefund = stripeService.refundPaymentIntent(orderItem.getOrder().getPayment().getPgPaymentId(),
                    refundAmount, orderItemId);
        } catch (InvalidRequestException e) {
            // Stripe rejected the request, so no money moved: let the admin approve or reject again.
            // Other errors (timeouts, network) stay PROCESSING: the refund may have happened, so retry Approve.
            orderItemService.cancelRefundProcessing(orderItemId);
            throw e;
        }
        // Step 3 (own transaction): PROCESSING -> COMPLETED, restore stock and key.
        return ResponseEntity.ok(orderItemService.refundlUserOrderItem(orderItemId, RefundStatus.COMPLETED, stripeRefund.getId(), refundAccept));
    }

    @PatchMapping("/users/{userId}/order/{orderItemId}/request-refund")
    public ResponseEntity<MessageResponse> requestForRefund(@PathVariable Long orderItemId, @PathVariable Long userId,
            @RequestBody RefundRequest refundRequest) {
        Long loggedInUserId = authUtils.loggedInUserId();
        if (!loggedInUserId.equals(userId)) {
            throw new APIException("Only user order this product can request for a refund");
        }
        orderItemService.requestForRefund(orderItemId, refundRequest);
        MessageResponse messageResponse = new MessageResponse();
        messageResponse.setMessage("Send request for a refund successfully!");
        return new ResponseEntity<>(messageResponse, HttpStatus.OK);
    }

    @PatchMapping("/users/{userId}/order/{orderItemId}/reveal-key")
    public ResponseEntity<String> revealKey(@PathVariable Long orderItemId, @PathVariable Long userId) {
        Long loggedInUserId = authUtils.loggedInUserId();
        if (!loggedInUserId.equals(userId)) {
            throw new APIException("Only user order this product can reveal the key");
        }
        String key = orderItemService.revealGameKey(orderItemId);
        return new ResponseEntity<>(key, HttpStatus.OK);
    }

    @GetMapping("/admin/refunds")
    public ResponseEntity<List<RefundDTO>> getAllRefunds() {
        List<RefundDTO> refunds = orderItemService.getAllRefunds();
        return ResponseEntity.ok(refunds);
    }

    @PatchMapping("/admin/orders/items/{orderItemId}/reject-refund")
    public ResponseEntity<OrderItemDTO> rejectRefund(
            @PathVariable Long orderItemId,
            @org.springframework.web.bind.annotation.RequestBody RefundAccept refundAccept) {
        OrderItemDTO result = orderItemService.rejectRefundItem(orderItemId, refundAccept);
        return ResponseEntity.ok(result);
    }
}
