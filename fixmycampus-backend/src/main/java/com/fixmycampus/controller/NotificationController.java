package com.fixmycampus.controller;

import com.fixmycampus.dto.ApiResponse;
import com.fixmycampus.dto.NotificationResponse;
import com.fixmycampus.entity.User;
import com.fixmycampus.service.NotificationService;
import com.fixmycampus.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getNotifications(@AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Notifications", notificationService.getUserNotifications(currentUser)));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read", notificationService.markAsRead(id, currentUser)));
    }
}
