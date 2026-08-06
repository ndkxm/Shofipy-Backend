package com.ecommerce.project.service;


import com.ecommerce.project.dto.CartDTO;
import com.ecommerce.project.dto.MergeCartItemDTO;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

public interface CartService {
    @Transactional
    public CartDTO addProductToCart(Long productId);
    public List<CartDTO> getAllCarts();
    public CartDTO getUserCart(Long userId);

    @Transactional
    public String deleteProduct(Long cartId, Long productId);
    public void updateProductInCart(Long cartId, Long productId);
    public void mergeCart(Long userId, List<MergeCartItemDTO> items);
}
