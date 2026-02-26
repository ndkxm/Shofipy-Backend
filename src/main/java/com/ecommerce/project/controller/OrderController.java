package com.ecommerce.project.controller;

import com.ecommerce.project.payload.OrderDTO;
import com.ecommerce.project.payload.OrderRequest;
import com.ecommerce.project.service.OrderService;
import com.ecommerce.project.service.ProductService;
import com.ecommerce.project.utils.AuthUtils;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class OrderController {
    @Autowired
    private OrderService orderService;

    @Autowired
    private AuthUtils authUtils;

    @PostMapping("/order/users/payments/{paymentMethod}")
    @Operation(description = "Make an order")
    public ResponseEntity<OrderDTO> orderProducts(@PathVariable String paymentMethod,
                                                  @RequestBody OrderRequest orderRequest){
        String email = authUtils.loggedInUserEmail();
        OrderDTO order = orderService.placeOrder(
                email,
                paymentMethod,
                orderRequest.getAddressId(),
                orderRequest.getPgName(),
                orderRequest.getPgStatus(),
                orderRequest.getPgResponseMessage(),
                orderRequest.getPgPaymentId()
        );
        return new ResponseEntity<>(order, HttpStatus.OK);
    }
}
