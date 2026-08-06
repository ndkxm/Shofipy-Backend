package com.ecommerce.project.service.impl;

import com.ecommerce.project.repository.OrderRepository;
import com.ecommerce.project.repository.PaymentRepository;
import com.ecommerce.project.repository.ProductRepository;
import com.ecommerce.project.repository.RefundRepository;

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

    /**
     * Chuyển đổi OrderItem entity sang DTO với đầy đủ thông tin:
     * - gameKeyCode chỉ được trả về sau khi user đã reveal (isRevealed = true)
     * - refundStatus được lấy từ quan hệ Refund nếu tồn tại
     */
    private OrderItemDTO mapOrderItem(OrderItem orderItem) {
        OrderItemDTO dto = modelMapper.map(orderItem, OrderItemDTO.class);

        dto.setRevealed(orderItem.isRevealed());
        if (!orderItem.isRevealed() && dto.getGameKey() != null) {
            dto.getGameKey().setGameKeyCode(null);
        }

        if (orderItem.getRefund() != null) {
            dto.setRefundStatus(orderItem.getRefund().getStatus().name());
        }

        return dto;
    }

    @Override
    public void assignGameKey(OrderItem orderItem) {
        GameKey gameKey = gameKeyServiceImp.getAvailableGameKey(orderItem.getProduct().getProductId());

        System.out.println("Fetched id = " + gameKey.getGameKeyId());

        orderItem.setGameKey(gameKey);

        System.out.println("Before save id = " + gameKey.getGameKeyId());

        gameKey.setStatus(GameKeyStatus.SOLD);

        gameKeyRepository.save(gameKey);

        System.out.println("After save id = " + gameKey.getGameKeyId());
        orderItemRepository.save(orderItem);
    }

    @Override
    public void requestForRefund(Long orderItemId, RefundRequest refundRequest) {
        OrderItem orderItem = orderItemRepository.findById(orderItemId).orElseThrow(
                () -> new ResourceNotFoundException("Order Item", "orderItemId", orderItemId));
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
    public String revealGameKey(Long orderItemId) {
        OrderItem orderItem = orderItemRepository.findById(orderItemId).orElseThrow(
                () -> new ResourceNotFoundException("Order Item", "orderItemId", orderItemId));
        if (orderItem.getOrder().getOrderStatus() != OrderStatus.PAID) {
            throw new APIException("Cannot reveal key: order has not been paid.");
        }

        if (orderItem.getRefund() != null && orderItem.getRefund().getStatus() == RefundStatus.PENDING) {
            throw new APIException("Cannot reveal key: refund is in progress.");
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
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public OrderItemDTO refundlUserOrderItem(Long orderItemId, Long userId, RefundStatus refundStatus,
            String stripeRefundId, RefundAccept refundAccept) {
        OrderItem orderItem = orderItemRepository.findById(orderItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Order Item", "orderItemId", orderItemId));

        Refund refund = refundRepository.findByOrderItemOrderItemId(orderItemId);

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
        OrderItem orderItem = orderItemRepository.findById(orderItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Order Item", "orderItemId", orderItemId));

        Refund refund = refundRepository.findByOrderItemOrderItemId(orderItemId);
        if (refund == null) {
            throw new APIException("No refund request found for this order item.");
        }
        if (refund.getStatus() != RefundStatus.PENDING) {
            throw new APIException("Only PENDING refund requests can be rejected.");
        }

        refund.setStatus(RefundStatus.REJECTED);
        refund.setAdminNote(refundAccept.getAdminNote());
        refundRepository.save(refund);

        // Re-fetch để lấy trạng thái mới nhất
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
