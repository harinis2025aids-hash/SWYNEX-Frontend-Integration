package com.fixmycampus.service;

import com.fixmycampus.dto.LoginRequest;
import com.fixmycampus.dto.LoginResponse;
import com.fixmycampus.dto.RegisterRequest;
import com.fixmycampus.dto.UserResponse;
import com.fixmycampus.entity.Department;
import com.fixmycampus.entity.User;
import com.fixmycampus.enums.UserRole;
import com.fixmycampus.exception.BadRequestException;
import com.fixmycampus.exception.ResourceNotFoundException;
import com.fixmycampus.repository.DepartmentRepository;
import com.fixmycampus.repository.UserRepository;
import com.fixmycampus.security.CustomUserDetailsService;
import com.fixmycampus.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final UserService userService;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email is already registered: " + request.getEmail());
        }

        UserRole requestedRole = request.getRole() != null ? request.getRole() : UserRole.STUDENT;
        if (requestedRole == UserRole.ADMIN || requestedRole == UserRole.MAINTENANCE_STAFF) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            boolean isAdmin = auth != null && auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            if (!isAdmin) {
                throw new BadRequestException("Only administrators can create ADMIN or MAINTENANCE_STAFF accounts");
            }
        }

        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail().toLowerCase().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(requestedRole)
                .registrationOrEmployeeId(request.getRegistrationOrEmployeeId())
                .phone(request.getPhone())
                .department(department)
                .active(true)
                .build();

        return userService.toResponse(userRepository.save(user));
    }

    public LoginResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail().toLowerCase().trim(), request.getPassword())
        );

        User user = userService.getByEmail(request.getEmail().toLowerCase().trim());
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtService.generateToken(userDetails, user.getRole().name());

        return LoginResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .build();
    }
}
