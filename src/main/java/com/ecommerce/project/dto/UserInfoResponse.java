package com.ecommerce.project.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class UserInfoResponse {
    private Long id;

    private String username;

    private String email;

    private String role;

    private String avatar;

    private LocalDateTime createdAt;

    public UserInfoResponse(Long id, String username, String role, String jwtToken, String email, String avatar) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.email = email;
        this.avatar = avatar;
    }

    public UserInfoResponse(Long id, String username, String role) {
        this.id = id;
        this.username = username;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }
}
