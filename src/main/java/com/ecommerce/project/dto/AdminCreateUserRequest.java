package com.ecommerce.project.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdminCreateUserRequest {
    @NotBlank
    @Size(min = 3, max = 50, message = "Username must contain at least 3 characters and max 50 characters!")
    private String username;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Size(min = 8, message = "Password must contain at least 8 characters!")
    private String password;

    // "user" | "admin" | "staff"  — defaults to "user" if null
    private String role;
}
