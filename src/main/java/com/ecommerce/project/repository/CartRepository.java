package com.ecommerce.project.repository;

import com.ecommerce.project.entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {

    @Query("SELECT c from Cart c WHERE c.user.userId = ?1")
    Cart findCartByUserId(Long userId);

    @Query("SELECT c FROM Cart c JOIN FETCH c.cartItems ci JOIN FETCH  ci.product p WHERE p.id = ?1" )
    List<Cart> findCartsByProductId(Long productId);
}
