package com.ecommerce.project.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserUpdateInfoRequest {
    private String username;

    private String email;
}
