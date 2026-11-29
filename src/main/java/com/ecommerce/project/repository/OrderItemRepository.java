package com.ecommerce.project.repository;

import com.ecommerce.project.entity.OrderItem;

import jakarta.persistence.LockModeType;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem,Long> {

    // SELECT ... FOR UPDATE: serializes "reveal key" vs "request refund" on the same item.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT oi FROM OrderItem oi WHERE oi.orderItemId = ?1")
    Optional<OrderItem> findByIdForUpdate(Long orderItemId);
}
