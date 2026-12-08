package com.fixmycampus.dto;

import com.fixmycampus.enums.UserRole;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class UserResponse {
    private Long id;
    private String fullName;
    private String email;
    private UserRole role;
    private String registrationOrEmployeeId;
    private String phone;
    private String departmentName;
    private boolean active;
    private LocalDateTime createdAt;
}
