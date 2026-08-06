package com.ecommerce.project.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Tóm tắt thông tin user — dùng trong OrderDTO để tránh circular reference
 * khi serialize (User entity → orders → OrderItem → Order → User → ...).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserSummaryDTO {
    private Long userId;
    private String username;
    private String email;
}
