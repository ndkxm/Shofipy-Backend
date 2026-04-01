package com.ecommerce.project.service;

import com.ecommerce.project.exceptions.APIException;
import com.ecommerce.project.exceptions.ResourceNotFoundException;
import com.ecommerce.project.model.Cart;
import com.ecommerce.project.model.CartItem;
import com.ecommerce.project.model.Product;
import com.ecommerce.project.payload.CartDTO;
import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.repositories.CartItemRepository;
import com.ecommerce.project.repositories.CartRepository;
import com.ecommerce.project.repositories.ProductRepository;
import com.ecommerce.project.utils.AuthUtils;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class CartServiceImp implements CartService {

    @Autowired
    CartRepository cartRepository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    CartItemRepository cartItemRepository;

    @Autowired
    AuthUtils authUtils;

    @Autowired
    ModelMapper modelMapper;

    @Override
    public CartDTO addProductToCart(Long productId, Long quantity) {
        // Check if Logged-in user has cart already?
        Cart cart = createCart();

        // Retrieve product's info
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
        CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cart.getCartId(), productId);

        // Perform Validation
        if (cartItem != null) {
            throw new APIException("Product already exists");
        }

        if (product.getQuantity() == 0) {
            throw new APIException("Product is not available");
        }

        if (product.getQuantity() < quantity) {
            throw new APIException("Please make an order of " + product.getProductName()
                    + "less than or equal to the quantity: " + product.getQuantity());
        }
        cartItem = new CartItem();
        cartItem.setProduct(product);
        cartItem.setCart(cart);
        cartItem.setQuantity(quantity);
        cartItem.setDiscount(product.getDiscount());
        cartItem.setPrice(product.getSpecialPrice());

        cartItemRepository.save(cartItem);

        product.setQuantity(product.getQuantity() - quantity);

        cart.setTotalPrice(cart.getTotalPrice() + (cartItem.getPrice() * quantity));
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
    public CartDTO addProductToCartUnauthenticated(Long productId, Long quantity) {
        return null;
    }

    @Override
    public List<CartDTO> getAllCarts() {
        List<Cart> carts = cartRepository.findAll();
        List<CartDTO> cartDTOList = carts.stream().map(cart -> {
            CartDTO map = modelMapper.map(cart, CartDTO.class);
            List<ProductDTO> productDTOList = cart.getCartItems().stream()
                    .map(item -> {
                        item.getProduct().setQuantity(item.getQuantity());
                        return modelMapper.map(item.getProduct(), ProductDTO.class);
                    }).toList();
            map.setProducts(productDTOList);
            return map;
        }).toList();
        return cartDTOList;
    }

    @Override
    public CartDTO getUserCart(String email) {
        Cart cart = cartRepository.findCartByEmail(email);
        if (cart == null) {
            return null;
        }
        CartDTO cartDTO = modelMapper.map(cart, CartDTO.class);
        List<ProductDTO> productDTOList = cart.getCartItems().stream().map(
                item -> {
                    item.getProduct().setQuantity(item.getQuantity());
                    return modelMapper.map(item.getProduct(), ProductDTO.class);
                }).toList();
        cartDTO.setProducts(productDTOList);
        return cartDTO;
    }

    @Transactional
    @Override
    public CartDTO updateProductQuantity(Long productId, Long quantity, Long operation) {
        Cart cart = cartRepository.findCartByEmail(authUtils.loggedInUserEmail());
        if (cart == null) {
            throw new ResourceNotFoundException("Cart", "email", authUtils.loggedInUserEmail());
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        if (product.getQuantity() == 0) {
            throw new APIException("Product is not available");
        }

        if (product.getQuantity() < quantity) {
            throw new APIException("Please make an order of " + product.getProductName()
                    + "less than or equal to the quantity: " + product.getQuantity());
        }

        CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cart.getCartId(), productId);
        if (cartItem == null) {
            throw new APIException("Product is not in the cart");
        }

        Long newQuantity = cartItem.getQuantity() + quantity;
        if (newQuantity < 0) {
            throw new APIException("Quantity cannot be negative");
        }

        if (newQuantity == 0) {
            deleteProduct(cart.getCartId(), productId);
        } else {
            cartItem.setPrice(product.getSpecialPrice());
            if (operation == 1) {
                cartItem.setQuantity(quantity + cartItem.getQuantity());
            }
            else {
                cartItem.setQuantity(cartItem.getQuantity() - quantity);
            }
            cartItem.setDiscount(product.getDiscount());
            cart.setTotalPrice(cart.getTotalPrice() + (cartItem.getPrice() * cartItem.getQuantity()));
            cartRepository.save(cart);
        }
        CartItem updatedCartItem = cartItemRepository.save(cartItem);

        if (updatedCartItem.getQuantity() == 0) {
            cartItemRepository.deleteById(updatedCartItem.getCartItemId());
        }
        CartDTO cartDTO = modelMapper.map(updatedCartItem, CartDTO.class);
        Stream<ProductDTO> productDTOStream = cart.getCartItems().stream().map(
                item -> {
                    ProductDTO map = modelMapper.map(item.getProduct(), ProductDTO.class);
                    item.getProduct().setQuantity(item.getQuantity());
                    return map;
                });
        cartDTO.setProducts(productDTOStream.toList());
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

        cart.setTotalPrice(cart.getTotalPrice() - (cartItem.getPrice() * cartItem.getQuantity()));

        cartItemRepository.deleteCartItemByCartIdAndProductId(cartId, productId);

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

        double cartPrice = cart.getTotalPrice() - (cartItem.getPrice() * cartItem.getQuantity());
        cartItem.setPrice(product.getSpecialPrice() * cartItem.getQuantity());
        cart.setTotalPrice(cartPrice + cartItem.getPrice());
    }

    @Override
    @Transactional
    public void mergeCart(Long cartId, List<Product> productList) {

        Cart userCart = cartRepository.findById(cartId)
                .orElseThrow(() -> new RuntimeException("Cart not found"));

        for (Product product : productList) {

            Product dbProduct = productRepository.findById(product.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            Optional<CartItem> existingItem = Optional
                    .ofNullable(cartItemRepository.findCartItemByProductIdAndCartId(cartId, product.getProductId()));

            if (existingItem.isPresent()) {
                continue;
            } else {
                CartItem newItem = new CartItem();
                newItem.setCart(userCart);
                newItem.setProduct(dbProduct);
                newItem.setQuantity(product.getQuantity());
                newItem.setDiscount(dbProduct.getDiscount());
                newItem.setPrice(dbProduct.getSpecialPrice());
                cartItemRepository.save(newItem);
            }

            // update stock
            dbProduct.setQuantity(dbProduct.getQuantity() - product.getQuantity());
            productRepository.save(dbProduct);
        }

        // recalc total
        double total = userCart.getCartItems().stream()
                .mapToDouble(i -> i.getPrice() * i.getQuantity())
                .sum();

        userCart.setTotalPrice(total);
        cartRepository.save(userCart);
    }

    private Cart createCart() {
        Cart cart = cartRepository.findCartByEmail(authUtils.loggedInUserEmail());
        if (cart == null) {
            Cart newCart = new Cart();
            newCart.setUser(authUtils.loggedInUser());
            newCart.setTotalPrice(0.00);
            cartRepository.save(newCart);
            return newCart;
        }
        return cart;
    }
}
