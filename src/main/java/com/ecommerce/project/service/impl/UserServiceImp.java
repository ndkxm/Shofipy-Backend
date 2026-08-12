package com.ecommerce.project.service.impl;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.entity.AppRole;
import com.ecommerce.project.entity.Role;
import com.ecommerce.project.entity.User;
import com.ecommerce.project.repository.RoleRepository;
import com.ecommerce.project.repository.UserRepository;
import com.ecommerce.project.repository.OrderRepository;
import com.ecommerce.project.repository.RefreshTokenRepository;
import com.ecommerce.project.repository.ResetTokenRepository;
import com.ecommerce.project.dto.AdminCreateUserRequest;
import com.ecommerce.project.dto.AdminUpdateRoleRequest;
import com.ecommerce.project.dto.UserUpdateInfoRequest;
import com.ecommerce.project.dto.UserUpdatePasswordRequest;
import com.ecommerce.project.dto.UserInfoResponse;
import com.ecommerce.project.dto.UserUpdateInfoResponse;
import com.ecommerce.project.dto.AdminUserResponse;
import com.ecommerce.project.service.FileService;
import com.ecommerce.project.service.UserService;
import com.ecommerce.project.util.AuthUtils;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImp implements UserService {

    private final FileService fileService;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;
    private final RoleRepository roleRepository;
    private final AuthUtils authUtils;
    private final OrderRepository orderRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final ResetTokenRepository resetTokenRepository;

    @Override
    public void updateAvatarByUserId(Long userId, MultipartFile file) throws IOException {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));
        String imageURL = fileService.uploadImage(file);
        user.setAvatar(imageURL);
        userRepository.save(user);
    }

    @Override
    public UserUpdateInfoResponse updateInfoByUserId(Long userId, UserUpdateInfoRequest userInfo) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));
        user.setUsername(userInfo.getUsername());
        user.setEmail(userInfo.getEmail());
        userRepository.save(user);
        return modelMapper.map(user, UserUpdateInfoResponse.class);
    }

    @Override
    public void updateUserPassword(Long userId, UserUpdatePasswordRequest passwordInfo) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));

        if (!passwordEncoder.matches(passwordInfo.getCurrentPassword(), user.getPassword())) {
            throw new APIException("Current password is not correct!");
        }

        user.setPassword(passwordEncoder.encode(passwordInfo.getNewPassword()));
        userRepository.save(user);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public AdminUserResponse getAllUser(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder,
            String keyword) {
        Sort sortInfo = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);
        Specification<User> specification = Specification.where(null);

        if (keyword != null && !keyword.isEmpty()) {
            specification = specification.and(((root, query, criteriaBuilder) -> criteriaBuilder
                    .like(criteriaBuilder.lower(root.get("username")), "%" + keyword.toLowerCase() + "%")));
        }

        Page<User> userPage = userRepository.findAll(specification, pageable);

        if (userPage.isEmpty())
            return new AdminUserResponse();

        List<UserInfoResponse> userResponseList = userPage.stream()
                .map(user -> {
                    UserInfoResponse userInfoResponse = modelMapper.map(user, UserInfoResponse.class);
                    String role = user.getRole() != null
                            ? user.getRole().getRoleName().name()
                            : "ROLE_USER";
                    userInfoResponse.setRole(role);
                    return userInfoResponse;
                }).toList();

        AdminUserResponse adminUserResponse = new AdminUserResponse();
        adminUserResponse.setContent(userResponseList);
        adminUserResponse.setTotalPages(userPage.getTotalPages());
        adminUserResponse.setTotalElements(userPage.getTotalElements());
        adminUserResponse.setPageNumber(userPage.getNumber());
        adminUserResponse.setPageSize(userPage.getSize());
        adminUserResponse.setLastPage(userPage.isLast());

        return adminUserResponse;
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public UserInfoResponse createUser(AdminCreateUserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new APIException("Username '" + request.getUsername() + "' is already taken!");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new APIException("Email '" + request.getEmail() + "' is already in use!");
        }

        User user = new User(
                request.getUsername(),
                request.getEmail(),
                passwordEncoder.encode(request.getPassword()));

        Role role = resolveRole(request.getRole());
        user.setRole(role);
        userRepository.save(user);

        UserInfoResponse response = modelMapper.map(user, UserInfoResponse.class);
        response.setRole(role.getRoleName().name());
        return response;
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public UserInfoResponse updateUserRole(Long userId, AdminUpdateRoleRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));

        Role role = resolveRole(request.getRole());
        user.setRole(role);
        userRepository.save(user);

        UserInfoResponse response = modelMapper.map(user, UserInfoResponse.class);
        response.setRole(role.getRoleName().name());
        return response;
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteUser(Long userId) {
        Long currentUserId = authUtils.loggedInUserId();
        if (currentUserId.equals(userId)) {
            throw new APIException("Cannot delete your own account.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));
        performDelete(user);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public int deleteUsers(List<Long> userIds) {
        Long currentUserId = authUtils.loggedInUserId();
        if (userIds.contains(currentUserId)) {
            throw new APIException("Cannot delete your own account.");
        }
        List<User> users = userRepository.findAllById(userIds);
        for (User u : users) {
            performDelete(u);
        }
        return users.size();
    }

    @Override
    public BigDecimal getTotalSpent(Long userId) {
        return orderRepository.getTotalSpentByUserId(userId);
    }

    // ── private helpers ─────────────────────────────────────────────────────

    /**
     * Deletes a single user safely:
     *  1. Nullify order.user references (preserve order history)
     *  2. Delete refresh and reset tokens
     *  3. Delete the user (cascade handles Cart + CartItems)
     */
    private void performDelete(User user) {
        Long uid = user.getUserId();

        // 1. Detach user from orders so order history is preserved
        orderRepository.findAllByUserId(uid).forEach(order -> {
            order.setUser(null);
            orderRepository.save(order);
        });

        // 2. Delete related tokens
        refreshTokenRepository.deleteByUser(user);
        resetTokenRepository.deleteByUser(user);

        // 3. Delete user (cascade handles Cart + CartItems)
        userRepository.delete(user);
    }

    private Role resolveRole(String roleStr) {
        if (roleStr == null) roleStr = "user";
        return switch (roleStr.toLowerCase()) {
            case "admin" -> roleRepository.findByRoleName(AppRole.ROLE_ADMIN)
                    .orElseThrow(() -> new RuntimeException("Role ADMIN not found!"));
            case "staff" -> roleRepository.findByRoleName(AppRole.ROLE_STAFF)
                    .orElseThrow(() -> new RuntimeException("Role STAFF not found!"));
            default -> roleRepository.findByRoleName(AppRole.ROLE_USER)
                    .orElseThrow(() -> new RuntimeException("Role USER not found!"));
        };
    }
}
