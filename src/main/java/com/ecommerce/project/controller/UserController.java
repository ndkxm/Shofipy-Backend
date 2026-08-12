package com.ecommerce.project.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.dto.AdminCreateUserRequest;
import com.ecommerce.project.dto.AdminUpdateRoleRequest;
import com.ecommerce.project.dto.UserUpdateInfoRequest;
import com.ecommerce.project.dto.UserUpdatePasswordRequest;
import com.ecommerce.project.dto.UserInfoResponse;
import com.ecommerce.project.dto.UserUpdateInfoResponse;
import com.ecommerce.project.service.FileService;
import com.ecommerce.project.service.UserService;
import com.ecommerce.project.util.AuthUtils;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.DeleteMapping;

import static com.ecommerce.project.config.AppConstant.PAGE_NUMBER;
import static com.ecommerce.project.config.AppConstant.PAGE_SIZE;
import static com.ecommerce.project.config.AppConstant.SORT_ORDER;
import static com.ecommerce.project.config.AppConstant.SORT_PRODUCTS_BY;
import static com.ecommerce.project.config.AppConstant.SORT_USERS_BY;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.ecommerce.project.dto.BulkDeleteRequest;
import com.ecommerce.project.dto.APIResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.ecommerce.project.dto.AdminUserResponse;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class UserController {
    private final UserService userService;

    private final AuthUtils authUtils;

    @PutMapping("/user/{userId}/avatar")
    public void updateUserAvatar(@PathVariable Long userId, @RequestBody MultipartFile file) throws Exception {
        if (authUtils.loggedInUserId() != userId) {
            throw new APIException("Don't have authorization");
        }
        userService.updateAvatarByUserId(userId, file);
    }

    @PatchMapping("/user/{userId}/update")
    public ResponseEntity<UserUpdateInfoResponse> updateUserInfo(@PathVariable Long userId,
            @RequestBody UserUpdateInfoRequest userInfo) {
        if (authUtils.loggedInUserId() != userId) {
            throw new APIException("Don't have authorization");
        }
        UserUpdateInfoResponse response = userService.updateInfoByUserId(userId, userInfo);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PatchMapping("/user/{userId}/password")
    public void updateUserPassword(@PathVariable Long userId, @RequestBody UserUpdatePasswordRequest password) {
        if (authUtils.loggedInUserId() != userId) {
            throw new APIException("Don't have authorization");
        }
        userService.updateUserPassword(userId, password);
    }

    @GetMapping("/admin/users")
    @Operation(description = "Get All Users (Admin)")
    public ResponseEntity<AdminUserResponse> getAllUser(
            @RequestParam(name = "pageNumber", defaultValue = PAGE_NUMBER, required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = PAGE_SIZE, required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = SORT_USERS_BY) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = SORT_ORDER) String sortOrder,
            @RequestParam(name = "keyword", required = false) String keyword) {
        AdminUserResponse adminUserResponse = userService.getAllUser(pageNumber, pageSize, sortBy, sortOrder, keyword);
        return new ResponseEntity<>(adminUserResponse, HttpStatus.OK);
    }

    @PostMapping("/admin/users")
    @Operation(description = "Admin: Create a new user with specified role")
    public ResponseEntity<UserInfoResponse> adminCreateUser(
            @Valid @RequestBody AdminCreateUserRequest request) {
        UserInfoResponse created = userService.createUser(request);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/admin/users/{userId}/role")
    @Operation(description = "Admin: Update role of a user")
    public ResponseEntity<UserInfoResponse> adminUpdateUserRole(
            @PathVariable Long userId,
            @Valid @RequestBody AdminUpdateRoleRequest request) {
        UserInfoResponse updated = userService.updateUserRole(userId, request);
        return new ResponseEntity<>(updated, HttpStatus.OK);
    }

    @DeleteMapping("/admin/users/{userId}")
    @Operation(description = "Admin: Delete a single user")
    public ResponseEntity<APIResponse> adminDeleteUser(@PathVariable Long userId) {
        userService.deleteUser(userId);
        return new ResponseEntity<>(new APIResponse("User deleted successfully.", true), HttpStatus.OK);
    }

    @DeleteMapping("/admin/users/bulk")
    @Operation(description = "Admin: Bulk delete users by list of IDs")
    public ResponseEntity<APIResponse> adminBulkDeleteUsers(@RequestBody BulkDeleteRequest request) {
        int deleted = userService.deleteUsers(request.getUserIds());
        return new ResponseEntity<>(new APIResponse(deleted + " user(s) deleted successfully.", true), HttpStatus.OK);
    }

    @GetMapping("/user/{userId}/total-spent")
    @Operation(description = "Get total amount spent by the authenticated user")
    public ResponseEntity<Map<String, BigDecimal>> getUserTotalSpent(@PathVariable Long userId) {
        Long loggedInId = authUtils.loggedInUserId();
        if (!loggedInId.equals(userId)) {
            throw new APIException("Access denied: you can only view your own spending data.");
        }
        BigDecimal totalSpent = userService.getTotalSpent(userId);
        return ResponseEntity.ok(Map.of("totalSpent", totalSpent));
    }
}
