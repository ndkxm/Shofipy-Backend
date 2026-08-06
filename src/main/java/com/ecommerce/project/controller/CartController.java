package com.ecommerce.project.controller;

import com.ecommerce.project.entity.Cart;
import com.ecommerce.project.entity.Product;
import com.ecommerce.project.dto.CartDTO;
import com.ecommerce.project.dto.MergeCartItemDTO;
import com.ecommerce.project.service.CartService;
import com.ecommerce.project.util.AuthUtils;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class CartController {

    final CartService cartService;

    final AuthUtils authUtils;

    @PostMapping("/cart/products/{productId}")
    @Operation(description = "Add Product To Cart (quantity always 1)")
    public ResponseEntity<CartDTO> addProductToCart(@PathVariable Long productId) {
        CartDTO cartDTO = null;
        if (authUtils.loggedInUser() != null) {
            cartDTO = cartService.addProductToCart(productId);
        }
        return new ResponseEntity<>(cartDTO, HttpStatus.CREATED);
    }

    @GetMapping("/carts")
    @Operation(description = "Get All Carts")
    public ResponseEntity<List<CartDTO>> getAllCarts() {
        List<CartDTO> cartDTO = cartService.getAllCarts();
        return new ResponseEntity<>(cartDTO, HttpStatus.OK);
    }

    @GetMapping("/carts/users/cart")
    @Operation(description = "Get Current User's Cart")
    public ResponseEntity<CartDTO> getUserCart() {
        Long userId = authUtils.loggedInUserId();

        CartDTO cartDTO = cartService.getUserCart(userId);

        return new ResponseEntity<CartDTO>(cartDTO, HttpStatus.OK);
    }

    // Quantity adjustment endpoints removed — each cart item is always quantity 1

    @PostMapping("/carts/merge")
    public void mergeGuestCart(@RequestBody List<MergeCartItemDTO> items) {
        Long userId = authUtils.loggedInUser().getUserId();
        cartService.mergeCart(userId, items);
    }

    @DeleteMapping("/carts/{cartId}/products/{productId}")
    @Operation(description = "Delete Product In Cart")
    public ResponseEntity<String> deleteProductInCart(@PathVariable Long cartId, @PathVariable Long productId) {
        String deleteProduct = cartService.deleteProduct(cartId, productId);
        return new ResponseEntity<>(deleteProduct, HttpStatus.OK);
    }
}
