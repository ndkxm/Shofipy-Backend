package com.ecommerce.project.controller;

import com.ecommerce.project.entity.AppRole;
import com.ecommerce.project.entity.RefreshToken;
import com.ecommerce.project.entity.Role;
import com.ecommerce.project.entity.User;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.repository.RoleRepository;
import com.ecommerce.project.repository.UserRepository;
import com.ecommerce.project.security.jwt.JwtUtils;
import com.ecommerce.project.dto.LoginRequest;
import com.ecommerce.project.dto.LoginResponse;
import com.ecommerce.project.dto.SignUpRequest;
import com.ecommerce.project.dto.UserInfoResponse;
import com.ecommerce.project.dto.MessageResponse;
import com.ecommerce.project.dto.RefreshResponse;
import com.ecommerce.project.security.service.UserDetailsImp;
import com.ecommerce.project.service.RefreshTokenService;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;

    private final JwtUtils jwtUtils;

    private final UserRepository userRepository;

    private final RoleRepository roleRepository;

    private final PasswordEncoder passwordEncoder;

    private final RefreshTokenService refreshTokenService;

    @PostMapping("/login")
    @Operation(description = "Login")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getUsername(),
                            loginRequest.getPassword()));
        } catch (AuthenticationException e) {
            Map<String, Object> map = new HashMap<>();
            map.put("message", "Bad credentials");
            map.put("status", false);
            return new ResponseEntity<>(map, HttpStatus.UNAUTHORIZED);
        }
        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserDetailsImp userDetails = (UserDetailsImp) authentication.getPrincipal();

        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userDetails.getId().toString()));

        String accessToken = jwtUtils.generateAccessToken(userDetails);
        String refreshToken = jwtUtils.generateRefreshToken(userDetails);
        ResponseCookie responseCookie = jwtUtils.generateRefreshTokenCookie(refreshToken);

        refreshTokenService.createRefreshToken(user, refreshToken);

        String role = userDetails.getAuthorities().stream()
                .map(r -> r.getAuthority())
                .findFirst().orElse("ROLE_USER");
        UserInfoResponse userInfoResponse = new UserInfoResponse(
                userDetails.getId(),
                userDetails.getUsername(),
                role,
                accessToken.toString(),
                userDetails.getEmail(),
                userDetails.getAvatar());

        LoginResponse loginResponse = new LoginResponse();
        loginResponse.setAccessToken(accessToken);
        loginResponse.setUserInfoResponse(userInfoResponse);

        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, responseCookie.toString()).body(loginResponse);
    }

    @PostMapping("/register")
    @Operation(description = "Register")
    public ResponseEntity<?> registerUser(@Valid @RequestBody SignUpRequest signUpRequest) {
        if (userRepository.existsByUsername(signUpRequest.getUsername())) {
            return ResponseEntity.badRequest().body(new MessageResponse("Username is already taken!"));
        }

        if (userRepository.existsByEmail(signUpRequest.getEmail())) {
            return ResponseEntity.badRequest().body(new MessageResponse("Email is already in use!"));
        }

        if (!signUpRequest.getConfirmPassword().equals(signUpRequest.getPassword())) {
            return ResponseEntity.badRequest().body(new MessageResponse("Passwords do not match!"));
        }

        User user = new User(
                signUpRequest.getUsername(),
                signUpRequest.getEmail(),
                passwordEncoder.encode(signUpRequest.getPassword()));

        String signUpRequestRole = signUpRequest.getRole();
        Role role;

        if (signUpRequestRole == null) {
            role = roleRepository.findByRoleName(AppRole.ROLE_USER)
                    .orElseThrow(() -> new RuntimeException("Error: Role not found!"));
        } else {
            switch (signUpRequestRole) {
                case "admin":
                    role = roleRepository.findByRoleName(AppRole.ROLE_ADMIN)
                            .orElseThrow(() -> new RuntimeException("Error: Role not found!"));
                    break;
                case "staff":
                    role = roleRepository.findByRoleName(AppRole.ROLE_STAFF)
                            .orElseThrow(() -> new RuntimeException("Error: Role not found!"));
                    break;
                default:
                    role = roleRepository.findByRoleName(AppRole.ROLE_USER)
                            .orElseThrow(() -> new RuntimeException("Error: Role not found!"));
            }
        }
        user.setRole(role);
        userRepository.save(user);

        return ResponseEntity.ok(new MessageResponse("User registered successfully!"));
    }

    @PostMapping("/refresh")
    public ResponseEntity<RefreshResponse> renewAccessToken(HttpServletRequest request) {
        String tokenFromCookies = jwtUtils.getRefreshTokenFromCookie(request);
        RefreshToken refreshToken = refreshTokenService.verifyRefreshToken(tokenFromCookies);

        User user = userRepository.findByUserId(refreshToken.getUser().getUserId())
        .orElseThrow(() -> new ResourceNotFoundException("User", "userId", refreshToken.getUser().getUserId()));

        UserDetailsImp userDetails = UserDetailsImp.build(user);

        String accessToken = jwtUtils.generateAccessToken(userDetails);

        return ResponseEntity.ok(new RefreshResponse(accessToken));

    }

    @GetMapping("/username")
    @Operation(description = "Get Current User's Username")
    public String currentUser(Authentication authentication) {
        if (authentication != null) {
            return authentication.getName();
        }
        return "";
    }

    @GetMapping("/user")
    @Operation(description = "Get Current User Info")
    public ResponseEntity<?> currentUserInfo(Authentication authentication) {
        UserDetailsImp userDetails = (UserDetailsImp) authentication.getPrincipal();

        String role = authentication.getAuthorities().stream()
                .map(r -> r.getAuthority()).findFirst().orElse("ROLE_USER");
        UserInfoResponse response = new UserInfoResponse(userDetails.getId(), userDetails.getUsername(), role);
        return ResponseEntity.ok().body(response);
    }

    @PostMapping("/signout")
    @Operation(description = "Sign out")
    public ResponseEntity<?> logout(Authentication authentication, HttpServletRequest request) {
        String refreshToken = jwtUtils.getRefreshTokenFromCookie(request);
        if (refreshToken != null) {
            refreshTokenService.revokeRefreshToken(refreshToken);
        }

        ResponseCookie cleanCookie = jwtUtils.generateCleanCookies();

        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cleanCookie.toString())
                .body(new MessageResponse("Successfully logged out!"));
    }
}
