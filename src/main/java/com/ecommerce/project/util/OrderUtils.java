package com.ecommerce.project.util;

import java.util.ArrayList;
import java.util.List;

import org.modelmapper.ModelMapper;

import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.entity.Cart;
import com.ecommerce.project.entity.CartItem;
import com.ecommerce.project.entity.Order;
import com.ecommerce.project.entity.OrderItem;
import com.ecommerce.project.entity.Product;
import com.ecommerce.project.dto.OrderDTO;
import com.ecommerce.project.dto.OrderItemDTO;
import com.ecommerce.project.repository.CartItemRepository;
import com.ecommerce.project.repository.CartRepository;
import com.ecommerce.project.repository.OrderRepository;
import com.ecommerce.project.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderUtils {

    private final ProductRepository productRepository;

    private final OrderRepository orderRepository;

    private final ModelMapper modelMapper;

    private final CartItemRepository cartItemRepository;

    private final CartRepository cartRepository;

    
}
