package com.ecommerce.project.service.impl;

import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.entity.Cart;
import com.ecommerce.project.entity.CartItem;
import com.ecommerce.project.entity.Product;
import com.ecommerce.project.dto.CartDTO;
import com.ecommerce.project.dto.MergeCartItemDTO;
import com.ecommerce.project.dto.ProductDTO;
import com.ecommerce.project.repository.CartItemRepository;
import com.ecommerce.project.repository.CartRepository;
import com.ecommerce.project.repository.ProductRepository;
import com.ecommerce.project.util.AuthUtils;
import com.ecommerce.project.service.CartService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import org.modelmapper.ModelMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class CartServiceImp implements CartService {

    final CartRepository cartRepository;

    final ProductRepository productRepository;

    final CartItemRepository cartItemRepository;

    final AuthUtils authUtils;

    final ModelMapper modelMapper;

    @Transactional
    @Override
    public CartDTO addProductToCart(Long productId) {
        final long quantity = 1L;
        Cart cart = createCart();

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
        CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cart.getCartId(), productId);

        if (cartItem != null) {
            throw new APIException("Product already exists");
        }

        if (product.getQuantity() == 0) {
            throw new APIException("Product is not available");
        }

        if (availableStock(product) < quantity) {
            throw new APIException("Product " + product.getProductName() + " is out of available stock.");
        }

        cartItem = new CartItem();
        cartItem.setProduct(product);
        cartItem.setCart(cart);
        cartItem.setQuantity(quantity);
        cartItem.setDiscount(product.getDiscount());
        cartItem.setPrice(product.getSpecialPrice());

        cartItemRepository.save(cartItem);

        cart.setTotalPrice(cart.getTotalPrice().add(cartItem.getPrice().multiply(BigDecimal.valueOf(quantity))));
        cartRepository.save(cart);

        CartDTO cartDTO = modelMapper.map(cart, CartDTO.class);

        List<CartItem> cartItems = cart.getCartItems();
        Stream<ProductDTO> productDTOStream = cartItems.stream().map(item -> {
            ProductDTO map = modelMapper.map(item.getProduct(), ProductDTO.class);
            map.setQuantity(item.getQuantity());
            return map;
        });
        cartDTO.setProducts(productDTOStream.toList());
        return cartDTO;
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public List<CartDTO> getAllCarts() {
        List<Cart> carts = cartRepository.findAll();
        List<CartDTO> cartDTOList = carts.stream().map(cart -> {
            CartDTO map = modelMapper.map(cart, CartDTO.class);
            List<ProductDTO> productDTOList = cart.getCartItems().stream()
                    .map(item -> {
                        // Set on the DTO, never on the managed Product (its quantity is real stock).
                        ProductDTO dto = modelMapper.map(item.getProduct(), ProductDTO.class);
                        dto.setQuantity(item.getQuantity());
                        return dto;
                    }).toList();
            map.setProducts(productDTOList);
            return map;
        }).toList();
        return cartDTOList;
    }

    @Override
    public CartDTO getUserCart(Long userId) {
        Cart cart = cartRepository.findCartByUserId(userId);
        if (cart == null) {
            return null;
        }
        CartDTO cartDTO = modelMapper.map(cart, CartDTO.class);
        List<ProductDTO> productDTOList = cart.getCartItems().stream().map(
                item -> {
                    // Set on the DTO, never on the managed Product (its quantity is real stock).
                    ProductDTO dto = modelMapper.map(item.getProduct(), ProductDTO.class);
                    dto.setQuantity(item.getQuantity());
                    return dto;
                }).toList();
        cartDTO.setProducts(productDTOList);
        return cartDTO;
    }


    @Transactional
    @Override
    public String deleteProduct(Long cartId, Long productId) {
        Cart cart = cartRepository.findById(cartId).orElseThrow(
                () -> new ResourceNotFoundException("Cart", "cartId", cartId));

        CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cartId, productId);
        if (cartItem == null) {
            throw new ResourceNotFoundException("Product", "productId", productId);
        }

        cartItemRepository.deleteCartItemByCartIdAndProductId(cartId, productId);

        BigDecimal total = cart.getCartItems().stream()
                .map(i -> i.getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        cart.setTotalPrice(total);

        return "Product " + productId + " has been deleted";
    }

    @Override
    public void updateProductInCart(Long cartId, Long productId) {
        Cart cart = cartRepository.findById(cartId).orElseThrow(
                () -> new ResourceNotFoundException("Cart", "cartId", cartId));

        Product product = productRepository.findById(productId).orElseThrow(
                () -> new ResourceNotFoundException("Product", "productId", productId));

        CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cartId, productId);
        if (cartItem == null) {
            throw new ResourceNotFoundException("Product", "productId", productId);
        }

        BigDecimal cartPrice = cart.getTotalPrice()
                .subtract(cartItem.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity())));
        cartItem.setPrice(product.getSpecialPrice());
        cart.setTotalPrice(cartPrice.add(cartItem.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()))));

        cartItemRepository.save(cartItem);
        cartRepository.save(cart);
    }

    @Override
    @Transactional
    public void mergeCart(Long userId, List<MergeCartItemDTO> items) {

        Cart userCart = cartRepository.findCartByUserId(userId);
        if (userCart == null) {
            throw new ResourceNotFoundException("Cart", "userId", userId);
        }

        for (MergeCartItemDTO item : items) {
            if (item.getProductId() == null || item.getQuantity() == null || item.getQuantity() <= 0) continue;

            Product dbProduct = productRepository.findById(item.getProductId()).orElse(null);
            if (dbProduct == null) continue;

            if (availableStock(dbProduct) < item.getQuantity()) continue;

            Optional<CartItem> existingItem = Optional
                    .ofNullable(cartItemRepository.findCartItemByProductIdAndCartId(
                            userCart.getCartId(), item.getProductId()));

            if (existingItem.isPresent()) continue;

            CartItem newItem = new CartItem();
            newItem.setCart(userCart);
            newItem.setProduct(dbProduct);
            newItem.setQuantity(1L); // always 1 per game
            newItem.setDiscount(dbProduct.getDiscount());
            newItem.setPrice(dbProduct.getSpecialPrice());
            cartItemRepository.save(newItem);
        }

        // Recalculate total
        BigDecimal total = userCart.getCartItems().stream()
                .map(i -> i.getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        userCart.setTotalPrice(total);
        cartRepository.save(userCart);
    }

    private Cart createCart() {
        Cart cart = cartRepository.findCartByUserId(authUtils.loggedInUserId());
        if (cart == null) {
            Cart newCart = new Cart();
            newCart.setUser(authUtils.loggedInUser());
            newCart.setTotalPrice(BigDecimal.ZERO);
            cartRepository.save(newCart);
            return newCart;
        }
        return cart;
    }
    
    private long availableStock(Product product) {
        long reservedQuantity = product.getReservedQuantity() == null ? 0L : product.getReservedQuantity();
        return product.getQuantity() - reservedQuantity;
    }
}
