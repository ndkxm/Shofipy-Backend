package com.ecommerce.project.dto;
import java.math.BigDecimal;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RevenueChartDTO {
    List<String> label;
    List<BigDecimal> revenue;
    BigDecimal totalRevenue;
    String groupBy;
}
