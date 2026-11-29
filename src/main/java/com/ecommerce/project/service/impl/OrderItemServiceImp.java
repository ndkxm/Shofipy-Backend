package com.ecommerce.project.service.impl;

import com.ecommerce.project.repository.OrderRepository;
import com.ecommerce.project.repository.PaymentRepository;
import com.ecommerce.project.repository.ProductRepository;
import com.ecommerce.project.repository.RefundRepository;

import java.time.LocalDateTime;
import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.ui.ModelMap;

import com.ecommerce.project.dto.OrderDTO;
import com.ecommerce.project.dto.OrderItemDTO;
import com.ecommerce.project.dto.RefundAccept;
import com.ecommerce.project.dto.RefundDTO;
import com.ecommerce.project.dto.RefundRequest;
import com.ecommerce.project.entity.GameKey;
import com.ecommerce.project.entity.GameKeyStatus;
import com.ecommerce.project.entity.Order;
import com.ecommerce.project.entity.OrderItem;
import com.ecommerce.project.entity.OrderStatus;
import com.ecommerce.project.entity.Payment;
import com.ecommerce.project.entity.Product;
import com.ecommerce.project.entity.Refund;
import com.ecommerce.project.entity.RefundStatus;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.repository.GameKeyRepository;
import com.ecommerce.project.repository.OrderItemRepository;
import com.ecommerce.project.service.OrderItemService;
import com.ecommerce.project.util.AuthUtils;
import com.stripe.model.PaymentRecord;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderItemServiceImp implements OrderItemService {

    private final OrderRepository orderRepository;

    private final GameKeyServiceImp gameKeyServiceImp;

    private final OrderItemRepository orderItemRepository;

    private final GameKeyRepository gameKeyRepository;

    private final ProductRepository productRepository;

    private final PaymentRepository paymentRepository;

    private final RefundRepository refundRepository;

    private final ModelMapper modelMapper;

    private final AuthUtils authUtils;

    // Keep in sync with the Returns/Policy pages.
    private static final long REFUND_WINDOW_DAYS = 7;

    /** Loads the item only if it belongs to the logged-in user (prevents IDOR via guessed orderItemId). */
    // Row-locked: callers must be @Transactional so the lock is held until commit.
    private OrderItem findOwnOrderItem(Long orderItemId) {
        OrderItem orderItem = orderItemRepository.findByIdForUpdate(orderItemId).orElseThrow(
                () -> new ResourceNotFoundException("Order Item", "orderItemId", orderItemId));
        if (!orderItem.getOrder().getUser().getUserId().equals(authUtils.loggedInUserId())) {
            // Same message as "not found" so attackers can't probe which ids exist.
            throw new ResourceNotFoundException("Order Item", "orderItemId", orderItemId);
        }
        return orderItem;
    }

    private OrderItemDTO mapOrderItem(OrderItem orderItem) {
        OrderItemDTO dto = modelMapper.map(orderItem, OrderItemDTO.class);

        dto.setRevealed(orderItem.isRevealed());
        if (!orderItem.isRevealed() && dto.getGameKey() != null) {
            dto.getGameKey().setKeyCode(null);
        }

        if (orderItem.getRefund() != null) {
            dto.setRefundStatus(orderItem.getRefund().getStatus().name());
        }

        return dto;
    }

    @Override
    public void assignGameKey(OrderItem orderItem) {
        GameKey gameKey = gameKeyServiceImp.getAvailableGameKey(orderItem.getProduct().getProductId());
        orderItem.setGameKey(gameKey);
        gameKey.setStatus(GameKeyStatus.SOLD);
        gameKeyRepository.save(gameKey);
        orderItemRepository.save(orderItem);
    }

    @Override
    @Transactional
    public void requestForRefund(Long orderItemId, RefundRequest refundRequest) {
        OrderItem orderItem = findOwnOrderItem(orderItemId);
        if (orderItem.getOrder().getOrderStatus() != OrderStatus.PAID) {
            throw new APIException("Only paid orders can be refunded.");
        }
        if (orderItem.getOrder().getOrderDate().isBefore(LocalDateTime.now().minusDays(REFUND_WINDOW_DAYS))) {
            throw new APIException("Refunds are only accepted within " + REFUND_WINDOW_DAYS + " days of purchase.");
        }
        if (orderItem.isRevealed()) {
            throw new APIException("Cannot refund because this key was revealed before!");
        }
        if (orderItem.getRefund() != null) {
            throw new APIException("A refund request already exists for this item.");
        }

        Refund refund = new Refund();
        refund.setOrderItem(orderItem);
        refund.setAmount(orderItem.getOrderedProductPrice());
        refund.setReason(refundRequest.getReason());
        refund.setStatus(RefundStatus.PENDING);

        refundRepository.save(refund);

        orderItem.setRefund(refund);
        orderItemRepository.save(orderItem);
    }

    @Override
    @Transactional
    public String revealGameKey(Long orderItemId) {
        OrderItem orderItem = findOwnOrderItem(orderItemId);
        if (orderItem.getOrder().getOrderStatus() != OrderStatus.PAID) {
            throw new APIException("Cannot reveal key: order has not been paid.");
        }

        // Only a REJECTED refund lets the user see the key; PENDING/COMPLETED must not.
        if (orderItem.getRefund() != null && orderItem.getRefund().getStatus() != RefundStatus.REJECTED) {
            throw new APIException("Cannot reveal key: this item has a refund in progress or was refunded.");
        }
        if (orderItem.getGameKey() == null) {
            throw new APIException("Cannot reveal key: no key is assigned to this item.");
        }

        orderItem.setRevealed(true);
        orderItemRepository.save(orderItem);
        String key = orderItem.getGameKey().getKeyCode();
        return key;
    }

    private void restoreSale(OrderItem orderItem) {
        Product product = productRepository.findByProductIdForUpdate(orderItem.getProduct().getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId",
                        orderItem.getProduct().getProductId()));
        product.setQuantity(product.getQuantity() + orderItem.getQuantity());
        productRepository.save(product);

        GameKey gameKey = orderItem.getGameKey();
        gameKey.setStatus(GameKeyStatus.AVAILABLE);
        gameKeyRepository.save(gameKey);

        // Unlink so the refunded buyer no longer holds the key that goes back on sale
        // (and the next buyer's OrderItem can take this game_key_id without a unique clash).
        orderItem.setGameKey(null);
        orderItemRepository.save(orderItem);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public OrderItem startRefund(Long orderItemId) {
        OrderItem orderItem = orderItemRepository.findByIdForUpdate(orderItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Order Item", "orderItemId", orderItemId));
        Refund refund = orderItem.getRefund();
        // PROCESSING is accepted too: it is a retry after an interrupted Stripe call,
        // made safe by the Stripe idempotency key (same item -> same Stripe refund).
        if (refund == null || (refund.getStatus() != RefundStatus.PENDING
                && refund.getStatus() != RefundStatus.PROCESSING)) {
            throw new APIException("Only PENDING refund requests can be approved.");
        }
        refund.setStatus(RefundStatus.PROCESSING);
        refundRepository.save(refund);
        return orderItem;
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void cancelRefundProcessing(Long orderItemId) {
        OrderItem orderItem = orderItemRepository.findByIdForUpdate(orderItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Order Item", "orderItemId", orderItemId));
        Refund refund = orderItem.getRefund();
        if (refund != null && refund.getStatus() == RefundStatus.PROCESSING) {
            refund.setStatus(RefundStatus.PENDING);
            refundRepository.save(refund);
        }
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public OrderItemDTO refundlUserOrderItem(Long orderItemId, RefundStatus refundStatus,
            String stripeRefundId, RefundAccept refundAccept) {
        OrderItem orderItem = orderItemRepository.findByIdForUpdate(orderItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Order Item", "orderItemId", orderItemId));

        Refund refund = orderItem.getRefund();
        // Guards against two concurrent approvals both restoring stock / the key.
        if (refund == null || refund.getStatus() != RefundStatus.PROCESSING) {
            throw new APIException("Refund is not being processed (already completed?).");
        }

        refund.setStatus(refundStatus);
        refund.setStripeRefundId(stripeRefundId);
        refund.setAdminNote(refundAccept.getAdminNote());

        refundRepository.save(refund);

        restoreSale(orderItem);
        OrderItem updated = orderItemRepository.findById(orderItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Order Item", "orderItemId", orderItemId));
        return mapOrderItem(updated);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public OrderItemDTO rejectRefundItem(Long orderItemId, RefundAccept refundAccept) {
        // Same row lock as startRefund, so approve and reject can't interleave.
        OrderItem orderItem = orderItemRepository.findByIdForUpdate(orderItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Order Item", "orderItemId", orderItemId));

        Refund refund = orderItem.getRefund();
        if (refund == null) {
            throw new APIException("No refund request found for this order item.");
        }
        if (refund.getStatus() != RefundStatus.PENDING) {
            throw new APIException("Only PENDING refund requests can be rejected.");
        }

        refund.setStatus(RefundStatus.REJECTED);
        refund.setAdminNote(refundAccept.getAdminNote());
        refundRepository.save(refund);

        // Re-fetch
        OrderItem updated = orderItemRepository.findById(orderItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Order Item", "orderItemId", orderItemId));
        return mapOrderItem(updated);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public List<RefundDTO> getAllRefunds() {
        List<Refund> refunds = refundRepository.findAll();
        return refunds.stream().map(refund -> {
            RefundDTO dto = new RefundDTO();
            dto.setRefundId(refund.getRefundId());
            dto.setAmount(refund.getAmount());
            dto.setReason(refund.getReason());
            dto.setAdminNote(refund.getAdminNote());
            dto.setStatus(refund.getStatus() != null ? refund.getStatus().name() : null);
            dto.setRefundDate(refund.getRefundDate());
            dto.setStripeRefundId(refund.getStripeRefundId());
            if (refund.getOrderItem() != null) {
                dto.setOrderItemId(refund.getOrderItem().getOrderItemId());
                if (refund.getOrderItem().getProduct() != null) {
                    dto.setProductName(refund.getOrderItem().getProduct().getProductName());
                }
                if (refund.getOrderItem().getOrder() != null) {
                    dto.setOrderId(refund.getOrderItem().getOrder().getOrderId());
                    if (refund.getOrderItem().getOrder().getUser() != null) {
                        dto.setUserEmail(refund.getOrderItem().getOrder().getUser().getEmail());
                        dto.setUsername(refund.getOrderItem().getOrder().getUser().getUsername());
                    }
                }
            }
            return dto;
        }).toList();
    }
}
