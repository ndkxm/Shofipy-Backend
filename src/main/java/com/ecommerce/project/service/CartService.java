package com.ecommerce.project.service;

import com.ecommerce.project.model.Product;
import com.ecommerce.project.payload.CartDTO;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

public interface CartService {
    public CartDTO addProductToCart(Long productId, Long quantity);
    public CartDTO addProductToCartUnauthenticated(Long productId, Long quantity);
    public List<CartDTO> getAllCarts();
    public CartDTO getUserCart(String email);
    @Transactional
    public CartDTO updateProductQuantity(Long productId, Long quantity, Long operation);
    @Transactional
    public String deleteProduct(Long cartId, Long productId);
    public void updateProductInCart(Long cartId, Long productId);
    public void mergeCart(Long cartId, List<Product> productList);
}
