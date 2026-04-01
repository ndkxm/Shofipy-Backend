package com.ecommerce.project.controller;

import com.ecommerce.project.model.Cart;
import com.ecommerce.project.model.Product;
import com.ecommerce.project.payload.CartDTO;
import com.ecommerce.project.service.CartService;
import com.ecommerce.project.utils.AuthUtils;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CartController {

    @Autowired
    CartService cartService;

    @Autowired
    AuthUtils authUtils;

    @PostMapping("cart/products/{productId}/quantity/{quantity}")
    @Operation(description = "Add Product To Cart")
    public ResponseEntity<CartDTO> addProductToCart(@PathVariable Long productId,
            @PathVariable Long quantity) {
        CartDTO cartDTO;
                if (authUtils.loggedInUser() != null) {
                cartDTO  = cartService.addProductToCart(productId, quantity);
        }
        else {
                cartDTO = cartService.addProductToCartUnauthenticated(productId, quantity);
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
        String email = authUtils.loggedInUserEmail();

        CartDTO cartDTO = cartService.getUserCart(email);

        return new ResponseEntity<CartDTO>(cartDTO, HttpStatus.OK);
    }

    @PutMapping("/carts/products/{productId}/quantity/{operation}/{quantity}")
    @Operation(description = "Update Product's Quantity In Cart")
    public ResponseEntity<CartDTO> updateProductQuantityInCart(@PathVariable Long productId, @PathVariable Long quantity,
            @PathVariable String operation) {
        CartDTO cartDTO = cartService.updateProductQuantity(productId, quantity, 
                (long) (operation.equalsIgnoreCase("delete") ? -1 : 1));
        return new ResponseEntity<CartDTO>(cartDTO, HttpStatus.OK);
    }

    @PostMapping("/carts/{cartId}/merge")
    public void mergeGuestCart(@PathVariable Long cartId, @RequestBody List<Product> productList) {
        cartService.mergeCart(cartId, productList);
    }

    @DeleteMapping("carts/{cartId}/products/{productId}")
    @Operation(description = "Delete Product In Cart")
    public ResponseEntity<String> deleteProductInCart(@PathVariable Long cartId, @PathVariable Long productId) {
        String deleteProduct = cartService.deleteProduct(cartId, productId);
        return new ResponseEntity<>(deleteProduct, HttpStatus.OK);
    }
}
