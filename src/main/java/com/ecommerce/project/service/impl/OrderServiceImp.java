package com.ecommerce.project.service.impl;

import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.entity.*;
import com.ecommerce.project.dto.OrderDTO;
import com.ecommerce.project.dto.OrderItemDTO;
import com.ecommerce.project.dto.OrderResponse;
import com.ecommerce.project.dto.StripePaymentDTO;
import com.ecommerce.project.repository.*;
import com.ecommerce.project.service.CartService;
import com.ecommerce.project.service.OrderItemService;
import com.ecommerce.project.service.OrderService;
import com.ecommerce.project.util.AuthUtils;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrderServiceImp implements OrderService {

    private final CartRepository cartRepository;

    private final CartItemRepository cartItemRepository;

    private final PaymentRepository paymentRepository;

    private final OrderRepository orderRepository;

    private final OrderItemRepository orderItemRepository;

    private final ProductRepository productRepository;

    private final CartService cartService;

    private final ModelMapper modelMapper;

    private final AuthUtils authUtils;

    private final OrderItemService orderItemService;

    @Value("${checkout.pending-order-expiry-minutes:15}")
    private long pendingOrderExpiryMinutes;

    private void validateCartSnapshot(List<CartItem> cartItems) {
        for (CartItem cartItem : cartItems) {
            Product product = productRepository.findByProductIdForUpdate(cartItem.getProduct().getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "productId",
                            cartItem.getProduct().getProductId()));
            if (availableStock(product) < cartItem.getQuantity()) {
                throw new APIException("Insufficient stock for " + product.getProductName());
            }
            if (product.getSpecialPrice().compareTo(cartItem.getPrice()) != 0) {
                throw new APIException(
                        "Cart pricing changed for " + product.getProductName() + ". Refresh your cart and try again.");
            }
        }
    }

    private void reserveStock(List<CartItem> cartItems) {
        for (CartItem cartItem : cartItems) {
            Product product = productRepository.findByProductIdForUpdate(cartItem.getProduct().getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "productId",
                            cartItem.getProduct().getProductId()));
            if (availableStock(product) < cartItem.getQuantity()) {
                throw new APIException("Insufficient stock for " + product.getProductName());
            }
            product.setReservedQuantity(normalizedReservedQuantity(product) + cartItem.getQuantity());
            productRepository.save(product);
        }
    }

    private BigDecimal calculateCartTotal(List<CartItem> cartItems) {
        return cartItems.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<OrderItem> buildOrderItems(Order order, List<CartItem> cartItems) {
        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem cartItem : cartItems) {
            OrderItem orderItem = new OrderItem();
            orderItem.setProduct(cartItem.getProduct());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setDiscount(cartItem.getDiscount());
            orderItem.setOrderedProductPrice(cartItem.getPrice());
            orderItem.setOrder(order);
            orderItems.add(orderItem);
        }

        return orderItems;
    }

    private void validateOrderStillPayable(Order order) {
        for (OrderItem orderItem : order.getOrderItems()) {
            Product product = productRepository.findByProductIdForUpdate(orderItem.getProduct().getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "productId",
                            orderItem.getProduct().getProductId()));
            if (normalizedReservedQuantity(product) < orderItem.getQuantity()) {
                throw new APIException("Reserved stock is no longer available for " + product.getProductName());
            }
        }
    }

    private void convertReservationToSale(Order order) {
        for (OrderItem orderItem : order.getOrderItems()) {
            Product product = productRepository.findByProductIdForUpdate(orderItem.getProduct().getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "productId",
                            orderItem.getProduct().getProductId()));
            long reservedQuantity = normalizedReservedQuantity(product);
            if (reservedQuantity < orderItem.getQuantity()) {
                throw new APIException("Reserved quantity is inconsistent for " + product.getProductName());
            }
            product.setReservedQuantity(reservedQuantity - orderItem.getQuantity());
            product.setQuantity(product.getQuantity() - orderItem.getQuantity());
            productRepository.save(product);
        }
    }

    private void releaseReservation(Order order) {
        for (OrderItem orderItem : order.getOrderItems()) {
            Product product = productRepository.findByProductIdForUpdate(orderItem.getProduct().getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "productId",
                            orderItem.getProduct().getProductId()));
            long reservedQuantity = normalizedReservedQuantity(product);
            product.setReservedQuantity(Math.max(0, reservedQuantity - orderItem.getQuantity()));
            productRepository.save(product);
        }
    }

    private void restoreSale(Order order) {
        for (OrderItem orderItem : order.getOrderItems()) {
            Product product = productRepository.findByProductIdForUpdate(orderItem.getProduct().getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "productId",
                            orderItem.getProduct().getProductId()));
            product.setQuantity(product.getQuantity() + orderItem.getQuantity());
            productRepository.save(product);
        }
    }

    private void removePurchasedItemsFromCart(Order order) {
        Cart cart = cartRepository.findCartByUserId(order.getUser().getUserId());
        if (cart == null) {
            return;
        }

        for (OrderItem orderItem : order.getOrderItems()) {
            CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cart.getCartId(),
                    orderItem.getProduct().getProductId());
            if (cartItem == null) {
                continue;
            }
            long remainingQuantity = cartItem.getQuantity() - orderItem.getQuantity();
            if (remainingQuantity <= 0) {
                cartItemRepository.deleteCartItemByCartIdAndProductId(cart.getCartId(),
                        orderItem.getProduct().getProductId());
            } else {
                cartItem.setQuantity(remainingQuantity);
                cartItemRepository.save(cartItem);
            }
        }

        cart.setTotalPrice(calculateCartTotal(cartItemRepository.findAllByCart_CartId(cart.getCartId())));
        cartRepository.save(cart);
    }

    private boolean expectedAmountEquals(long expectedAmount, Long amountReceived) {
        return amountReceived != null && expectedAmount == amountReceived;
    }

    private String normalizeCurrency(String currency) {
        return currency == null || currency.isBlank() ? "usd" : currency.toLowerCase();
    }

    private long normalizedReservedQuantity(Product product) {
        return product.getReservedQuantity() == null ? 0L : product.getReservedQuantity();
    }

    private long availableStock(Product product) {
        return product.getQuantity() - normalizedReservedQuantity(product);
    }

    private OrderDTO mapOrder(Order order) {
        OrderDTO orderDTO = modelMapper.map(order, OrderDTO.class);
        if (orderDTO.getOrderItems() == null) {
            orderDTO.setOrderItems(new ArrayList<>());
        } else {
            orderDTO.getOrderItems().clear();
        }
        order.getOrderItems()
                .forEach(orderItem -> orderDTO.getOrderItems().add(modelMapper.map(orderItem, OrderItemDTO.class)));
        return orderDTO;
    }

    private boolean validateStatusTransition(OrderStatus currentStatus, OrderStatus nextStatus) {
        if (currentStatus == OrderStatus.CANCELLED || currentStatus == OrderStatus.EXPIRED
                || currentStatus == OrderStatus.DELIVERED) {
            return false;
        }
        return true;
    }

    @Override
    @Transactional
    public OrderDTO placeOrder(String email, String paymentMethod, String pgName, String pgStatus,
            String pgResponseMessage, String pgPaymentId) {

        User user = authUtils.loggedInUser();

        // Get user's cart
        Cart cart = cartRepository.findCartByUserId(user.getUserId());
        if (cart == null) {
            throw new ResourceNotFoundException("Cart", "email", email);
        }
        // Create order with payment info
        Order order = new Order();
        order.setUser(user);
        order.setOrderDate(LocalDateTime.now());
        order.setTotalAmount(cart.getTotalPrice());
        order.setCurrency("usd");
        order.setOrderStatus(OrderStatus.PAID);

        Payment payment = new Payment(paymentMethod, pgPaymentId, pgStatus, pgResponseMessage, pgName);
        payment.setOrder(order);
        payment = paymentRepository.save(payment);
        order.setPayment(payment);
        Order savedOrder = orderRepository.save(order);

        // Create orderItem from product in cart
        List<CartItem> cartItems = cart.getCartItems();
        if (cartItems.isEmpty()) {
            throw new APIException("Cart is empty");
        }

        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem cartItem : cartItems) {
            OrderItem orderItem = new OrderItem();
            orderItem.setProduct(cartItem.getProduct());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setDiscount(cartItem.getDiscount());
            orderItem.setOrderedProductPrice(cartItem.getPrice());
            orderItem.setOrder(order);
            orderItems.add(orderItem);
        }
        orderItems = orderItemRepository.saveAll(orderItems);
        order.setOrderItems(orderItems);

        // Update product stock
        cartItems.forEach(item -> {
            Long quantity = item.getQuantity();
            Product product = item.getProduct();
            product.setQuantity(product.getQuantity() - quantity);
            productRepository.save(product);
            // Clear cart
            cartService.deleteProduct(cart.getCartId(), product.getProductId());
        });
        OrderDTO orderDTO = modelMapper.map(savedOrder, OrderDTO.class);
        if (orderDTO.getOrderItems() == null) {
            orderDTO.setOrderItems(new ArrayList<>());
        }
        orderItems.forEach(orderItem -> {
            orderDTO.getOrderItems().add(modelMapper.map(orderItem, OrderItemDTO.class));
        });

        return orderDTO;
    }

    @Transactional
    public void assignKeyToOrderItem(Order order) {
        List<OrderItem> orderItems = order.getOrderItems();
        for (OrderItem orderItem : orderItems) {
            orderItemService.assignGameKey(orderItem);
        }
    }

    @Override
    @Transactional
    public Order createPendingStripeOrder(String email, StripePaymentDTO stripePaymentDTO) {

        User user = authUtils.loggedInUser();

        Cart cart = cartRepository.findCartByUserId(user.getUserId());
        if (cart == null || cart.getCartItems() == null || cart.getCartItems().isEmpty()) {
            throw new APIException("Cart is empty");
        }
        cancelExistingPendingOrders(user.getUserId(), "Superseded by a newer checkout session.");
        validateCartSnapshot(cart.getCartItems());
        BigDecimal totalAmount = calculateCartTotal(cart.getCartItems());
        reserveStock(cart.getCartItems());

        Order order = new Order();
        order.setUser(user);
        order.setOrderDate(LocalDateTime.now());
        order.setTotalAmount(totalAmount);
        order.setCurrency(normalizeCurrency(stripePaymentDTO.getCurrency()));
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        order.setExpiresAt(LocalDateTime.now().plusMinutes(pendingOrderExpiryMinutes));

        Payment payment = new Payment(
                stripePaymentDTO.getPaymentMethod() == null ? "stripe" : stripePaymentDTO.getPaymentMethod(),
                null,
                "PENDING_PAYMENT",
                "Waiting for Stripe payment confirmation.",
                "stripe");
        payment.setOrder(order);
        payment = paymentRepository.save(payment);
        order.setPayment(payment);

        Order savedOrder = orderRepository.save(order);
        List<OrderItem> orderItems = buildOrderItems(savedOrder, cart.getCartItems());
        savedOrder.setOrderItems(orderItemRepository.saveAll(orderItems));
        return orderRepository.save(savedOrder);
    }

    @Override
    @Transactional
    public OrderDTO markOrderPaidFromStripe(Long orderId, String paymentIntentId, Long amountReceived, String currency,
            String paymentStatus, String responseMessage) {
        // SELECT FOR UPDATE: tránh race condition khi Stripe gửi 2 payment_intent.succeeded đồng thời.
        // Thread thứ 2 block ở đây cho đến khi thread đầu commit → thấy PAID → return sớm.
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "orderId", orderId));

        if (!OrderStatus.PENDING_PAYMENT.equals(order.getOrderStatus())) {
            if (OrderStatus.PAID.equals(order.getOrderStatus())) {
                return mapOrder(order);
            }
            throw new APIException("Order is not payable in its current state.");
        }

        if (order.getExpiresAt() != null && order.getExpiresAt().isBefore(LocalDateTime.now())) {
            cancelPendingOrder(orderId, "Order expired before payment confirmation.", "EXPIRED");
            throw new APIException("Order is no longer payable because it expired.");
        }

        // Convert totalAmount to cents for Stripe comparison (scale=2, HALF_UP)
        long expectedAmount = order.getTotalAmount()
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
        if (!expectedAmountEquals(expectedAmount, amountReceived)) {
            throw new APIException("Stripe amount does not match the order total.");
        }

        String normalizedCurrency = normalizeCurrency(currency);
        if (!normalizedCurrency.equalsIgnoreCase(order.getCurrency())) {
            throw new APIException("Stripe currency does not match the order currency.");
        }

        validateOrderStillPayable(order);

        Payment payment = order.getPayment();
        if (payment.getPgPaymentId() == null || !paymentIntentId.equals(payment.getPgPaymentId())) {
            throw new APIException("Stripe payment intent does not match the pending order.");
        }
        if (paymentRepository.findByPgPaymentId(paymentIntentId).isPresent()
                && !"PENDING_PAYMENT".equals(payment.getPgStatus())
                && !"requires_payment_method".equals(payment.getPgStatus())) {
            return mapOrder(order);
        }
        payment.setPgPaymentId(paymentIntentId);
        payment.setPgStatus(paymentStatus);
        payment.setPgResponseMessage(responseMessage);
        payment.setPgName("stripe");
        paymentRepository.save(payment);

        convertReservationToSale(order);
        removePurchasedItemsFromCart(order);

        assignKeyToOrderItem(order);

        order.setOrderStatus(OrderStatus.PAID);
        order.setExpiresAt(null);
        orderRepository.save(order);

        return mapOrder(order);
    }

    @Override
    @Transactional
    public OrderDTO cancelPendingOrder(Long orderId, String cancellationReason, String nextStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "orderId", orderId));
        if (!OrderStatus.PENDING_PAYMENT.equals(order.getOrderStatus())) {
            return mapOrder(order);
        }

        releaseReservation(order);
        Payment payment = order.getPayment();
        if (payment != null) {
            payment.setPgStatus(nextStatus);
            payment.setPgResponseMessage(cancellationReason);
            paymentRepository.save(payment);
        }
        order.setOrderStatus(OrderStatus.valueOf(nextStatus));
        order.setExpiresAt(null);
        orderRepository.save(order);
        return mapOrder(order);
    }

    @Override
    @Transactional
    public void expirePendingOrders() {
        List<Order> expiredOrders = orderRepository.findAllByOrderStatusAndExpiresAtBefore(
                OrderStatus.PENDING_PAYMENT,
                LocalDateTime.now());
        expiredOrders
                .forEach(order -> cancelPendingOrder(order.getOrderId(), "Pending payment window expired.", "EXPIRED"));
    }

    private void cancelExistingPendingOrders(Long userId, String cancellationReason) {
        List<Order> pendingOrders = orderRepository.findAllByUserUserIdAndOrderStatus(userId,
                OrderStatus.PENDING_PAYMENT);
        pendingOrders.forEach(order -> cancelPendingOrder(order.getOrderId(), cancellationReason, "CANCELLED"));
    }

    @Override
    @Transactional
    public OrderDTO getUserOrder(Long orderId, Long userId) {
        Order order = orderRepository.findByOrderIdAndUserUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "orderId", orderId));
        return mapOrder(order);
    }

    @Override
    @Transactional
    public List<OrderDTO> getUserOrders(Long userId) {
        return orderRepository.findAllByUserId(userId)
                .stream()
                .map(this::mapOrder)
                .toList();
    }

    @Override
    @Transactional
    public OrderDTO cancelUserOrder(Long orderId, Long userId, String paymentStatus, String paymentMessage) {
        Order order = orderRepository.findByOrderIdAndUserUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "orderId", orderId));

        if (!OrderStatus.PAID.equals(order.getOrderStatus())) {
            throw new APIException("Only paid orders can be cancelled.");
        }

        restoreSale(order);

        Payment payment = order.getPayment();
        if (payment != null) {
            payment.setPgStatus(paymentStatus == null || paymentStatus.isBlank()
                    ? OrderStatus.CANCELLED.name()
                    : paymentStatus);
            payment.setPgResponseMessage(paymentMessage == null || paymentMessage.isBlank()
                    ? "Cancelled by customer."
                    : paymentMessage);
            paymentRepository.save(payment);
        }

        order.setOrderStatus(OrderStatus.CANCELLED);
        order.setExpiresAt(null);
        orderRepository.save(order);
        return mapOrder(order);
    }

    @Override
    public OrderResponse getAllOrder(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder,
            String keyword) {
        Sort sortInfo = sortOrder.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);

        Page<Order> orderPage;
        if (keyword != null && !keyword.trim().isEmpty()) {
            orderPage = orderRepository.searchOrders(keyword.trim(), pageable);
        } else {
            orderPage = orderRepository.findAll(pageable);
        }

        List<Order> orderList = orderPage.getContent();
        if (orderList.isEmpty()) {
            throw new APIException("No order found!");
        }
        List<OrderDTO> orderDTOList = orderList.stream().map(order -> modelMapper.map(order, OrderDTO.class)).toList();

        OrderResponse response = new OrderResponse();

        response.setContent(orderDTOList);
        response.setLastPage(orderPage.isLast());
        response.setPageNumber(orderPage.getNumber());
        response.setPageSize(orderPage.getSize());
        response.setTotalElements(orderPage.getTotalElements());
        response.setTotalPages(orderPage.getTotalPages());

        return response;
    }

    @Override
    @Transactional
    public OrderDTO updateOrderStatus(Long orderId, OrderStatus status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "OrderId", orderId));
        if (!validateStatusTransition(order.getOrderStatus(), status)) {
            throw new APIException("Cannot update from this status!");
        }
        order.setOrderStatus(status);
        orderRepository.save(order);

        return mapOrder(order);
    }
}
