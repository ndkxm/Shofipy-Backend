package com.ecommerce.project.dto.projection;

import java.math.BigDecimal;
import java.util.List;

public interface RevenueProjection {
    public String getLabel();

    public BigDecimal getRevenue();
}
