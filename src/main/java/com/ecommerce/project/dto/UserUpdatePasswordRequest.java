package com.ecommerce.project.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UserUpdatePasswordRequest {
    private String currentPassword;
    private String newPassword;
}
