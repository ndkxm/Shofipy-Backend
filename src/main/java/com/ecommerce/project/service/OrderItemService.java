package com.ecommerce.project.service;

import java.util.List;

import com.ecommerce.project.dto.OrderDTO;
import com.ecommerce.project.dto.OrderItemDTO;
import com.ecommerce.project.dto.RefundAccept;
import com.ecommerce.project.dto.RefundRequest;
import com.ecommerce.project.dto.RefundDTO;
import com.ecommerce.project.entity.OrderItem;
import com.ecommerce.project.entity.RefundStatus;

import jakarta.transaction.Transactional;

public interface OrderItemService {
    public void assignGameKey(OrderItem orderItem);

    public String revealGameKey(Long orderItemId);

    public void requestForRefund(Long orderItemId, RefundRequest refundRequest);

    /** PENDING -> PROCESSING under a row lock, before calling Stripe. */
    public OrderItem startRefund(Long orderItemId);

    /** PROCESSING -> PENDING when Stripe definitely did not create the refund. */
    public void cancelRefundProcessing(Long orderItemId);

    @Transactional
    public OrderItemDTO refundlUserOrderItem(Long orderItemId, RefundStatus refundStatus, String stripeRefundId, RefundAccept refundAccept);

    @Transactional
    public OrderItemDTO rejectRefundItem(Long orderItemId, RefundAccept refundAccept);

    public List<RefundDTO> getAllRefunds();
}
