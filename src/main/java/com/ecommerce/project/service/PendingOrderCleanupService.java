package com.ecommerce.project.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PendingOrderCleanupService {
    private final OrderService orderService;

    @Scheduled(fixedDelayString = "${checkout.pending-order-cleanup-ms:60000}")
    public void expirePendingOrders() {
        orderService.expirePendingOrders();
    }
}
