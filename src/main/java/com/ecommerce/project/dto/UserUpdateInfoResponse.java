package com.ecommerce.project.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class UserUpdateInfoResponse {
    private String username;
    private String email;
    private String avatar;
}
