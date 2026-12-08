package com.fixmycampus.service;

import com.fixmycampus.dto.UserResponse;
import com.fixmycampus.entity.User;
import com.fixmycampus.enums.UserRole;
import com.fixmycampus.exception.ResourceNotFoundException;
import com.fixmycampus.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    @Transactional(readOnly = true)
    public UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .registrationOrEmployeeId(user.getRegistrationOrEmployeeId())
                .phone(user.getPhone())
                .departmentName(user.getDepartment() != null ? user.getDepartment().getName() : null)
                .active(user.isActive())
                .createdAt(user.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllStaff() {
        return userRepository.findByRole(UserRole.MAINTENANCE_STAFF).stream().map(this::toResponse).toList();
    }
}
