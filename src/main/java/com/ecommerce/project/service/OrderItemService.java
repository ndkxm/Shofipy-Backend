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

    @Transactional
    public OrderItemDTO refundlUserOrderItem(Long orderItemId, Long userId, RefundStatus refundStatus, String stripeRefundId, RefundAccept refundAccept);

    @Transactional
    public OrderItemDTO rejectRefundItem(Long orderItemId, RefundAccept refundAccept);

    public List<RefundDTO> getAllRefunds();
}
