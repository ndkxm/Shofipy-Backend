package com.ecommerce.project.service;

import com.ecommerce.project.entity.RefreshToken;
import com.ecommerce.project.entity.User;

public interface RefreshTokenService {
    public RefreshToken createRefreshToken(User user, String token); 
    public RefreshToken verifyRefreshToken(String token);
    public void revokeRefreshToken(String token);
}
