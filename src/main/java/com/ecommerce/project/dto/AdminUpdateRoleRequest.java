package com.ecommerce.project.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminUpdateRoleRequest {
    // "user" | "admin" | "staff"
    @NotBlank
    private String role;
}
