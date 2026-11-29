package com.ecommerce.project.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Set;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode 
public class ProductDTO {
    private Long productId;
    private String productName;
    private String thumbnail;
    private Set<Long> categoriesId;
    private Set<Long> developersId;
    private Set<Long> genresId;
    private Long publisherId;
    private String description;
    private BigDecimal price;
    private Long quantity;
    private BigDecimal discount;
    private BigDecimal specialPrice;
    private boolean linux;
    private boolean windows;
    private boolean mac;

    public ProductDTO(Long productId, String productName) {
        this.productId = productId;
        this.productName = productName;
    }
}
