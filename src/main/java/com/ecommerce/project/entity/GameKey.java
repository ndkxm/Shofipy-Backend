package com.ecommerce.project.entity;

import jakarta.annotation.Generated;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "game_keys", indexes = { @Index(name = "idx_game_key_code", columnList = "gameKeyId") })
public class GameKey {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long gameKeyId;

    @Column(unique = true, nullable = false)
    private String keyCode;

    @Enumerated(EnumType.STRING)
    private GameKeyStatus status;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;
}
