package com.ecommerce.project.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Table(name = "order_item")
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long orderItemId;

    @ManyToOne
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;

    private Long quantity;

    @OneToOne
    @JoinColumn(name = "game_key_id")
    private GameKey gameKey;

    @Column(precision = 19, scale = 4)
    private BigDecimal discount;

    @Column(precision = 19, scale = 4)
    private BigDecimal orderedProductPrice;

    @OneToOne(mappedBy = "orderItem", fetch = FetchType.EAGER)
    private Refund refund;


    private boolean isRevealed;
}
