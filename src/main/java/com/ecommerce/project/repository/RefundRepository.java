package com.ecommerce.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ecommerce.project.entity.Refund;

@Repository
public interface RefundRepository extends JpaRepository<Refund, Long> {

    Refund findByOrderItemOrderItemId(Long orderItemId);
    
}
