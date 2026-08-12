package com.ecommerce.project.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.ecommerce.project.dto.AdminCreateUserRequest;
import com.ecommerce.project.dto.AdminUpdateRoleRequest;
import com.ecommerce.project.dto.UserUpdateInfoRequest;
import com.ecommerce.project.dto.UserUpdatePasswordRequest;
import com.ecommerce.project.dto.AdminUserResponse;
import com.ecommerce.project.dto.UserInfoResponse;
import com.ecommerce.project.dto.UserUpdateInfoResponse;

public interface UserService {
    public void updateAvatarByUserId(Long userId, MultipartFile file) throws IOException;

    public UserUpdateInfoResponse updateInfoByUserId(Long userId, UserUpdateInfoRequest userInfo);

    public void updateUserPassword(Long userId, UserUpdatePasswordRequest passwordInfo);

    public AdminUserResponse getAllUser(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder,
            String keyword);

    public UserInfoResponse createUser(AdminCreateUserRequest request);

    public UserInfoResponse updateUserRole(Long userId, AdminUpdateRoleRequest request);

    public void deleteUser(Long userId);

    public int deleteUsers(List<Long> userIds);

    public BigDecimal getTotalSpent(Long userId);
}
