package com.ecommerce.project.service;

public interface PasswordResetService {
    public void processRequest(String email);
    public String makeResetToken();
    public void sendEmail(String email, String token);
}
