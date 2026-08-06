package com.ecommerce.project.dto.projection;

import java.math.BigDecimal;

import com.ecommerce.project.dto.ProductDTO;
import com.ecommerce.project.entity.Product;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


public interface TopProductProjection {
    public String getProductName();
    public Long getProductId();
    public Long getSold();
}
