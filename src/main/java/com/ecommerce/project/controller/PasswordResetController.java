package com.ecommerce.project.controller;

import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.project.dto.ResetPasswordRequest;
import com.ecommerce.project.dto.ResetRequest;
import com.ecommerce.project.entity.ResetToken;
import com.ecommerce.project.entity.User;
import com.ecommerce.project.repository.ResetTokenRepository;
import com.ecommerce.project.repository.UserRepository;
import com.ecommerce.project.service.PasswordResetService;

import lombok.RequiredArgsConstructor;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class PasswordResetController {
    private final PasswordResetService passwordResetService;

    private final ResetTokenRepository resetTokenRepository;

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    @PostMapping("/reset-password")
    public ResponseEntity<String> requestReset(@RequestBody ResetRequest request) {

        passwordResetService.processRequest(request.getEmail());

        return new ResponseEntity<>("If an account exists with this email, a password reset link has been sent.",
                HttpStatus.OK);
    }

    @GetMapping("/reset-password")
    public ResponseEntity<String> validateToken(@RequestParam("token") String token) {
        Optional<ResetToken> tokenOpt = resetTokenRepository.findByToken(token);

        if (tokenOpt.isEmpty() || tokenOpt.get().isExpired()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid or expired token");
        }

        return ResponseEntity.ok("Token is valid");
    }

    @PostMapping("/reset-password/confirm")
    public ResponseEntity<String> resetPassword(@RequestBody ResetPasswordRequest request) {
        Optional<ResetToken> tokenOpt = resetTokenRepository.findByToken(request.getToken());

        if (tokenOpt.isEmpty() || tokenOpt.get().isExpired()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Token is invalid or expired");
        }

        ResetToken tokenRecord = tokenOpt.get();
        User user = tokenRecord.getUser();

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        resetTokenRepository.delete(tokenRecord);

        return ResponseEntity.ok("Password updated");
    }

}
