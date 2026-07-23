package com.ecommerce.project.service.impl;

import java.io.IOException;
import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.entity.User;
import com.ecommerce.project.repository.UserRepository;
import com.ecommerce.project.dto.UserUpdateInfoRequest;
import com.ecommerce.project.dto.UserUpdatePasswordRequest;
import com.ecommerce.project.dto.ProductDTO;
import com.ecommerce.project.dto.ProductResponse;
import com.ecommerce.project.dto.UserInfoResponse;
import com.ecommerce.project.dto.UserUpdateInfoResponse;
import com.ecommerce.project.dto.AdminUserResponse;
import com.ecommerce.project.service.FileService;
import com.ecommerce.project.service.UserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImp implements UserService {

    private final FileService fileService;

    private final UserRepository userRepository;

    private final ModelMapper modelMapper;

    private final PasswordEncoder passwordEncoder;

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
}
