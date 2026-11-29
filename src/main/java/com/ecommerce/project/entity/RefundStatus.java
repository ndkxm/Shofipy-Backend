package com.ecommerce.project.entity;

public enum RefundStatus {
    COMPLETED,
    REJECTED,
    PENDING,
    // Approved; Stripe call in flight (or interrupted). Blocks reject; approve may retry.
    PROCESSING
}
