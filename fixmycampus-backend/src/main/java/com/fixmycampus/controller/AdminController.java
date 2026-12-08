package com.fixmycampus.controller;

import com.fixmycampus.dto.ApiResponse;
import com.fixmycampus.dto.ComplaintResponse;
import com.fixmycampus.dto.UserResponse;
import com.fixmycampus.entity.ComplaintEscalation;
import com.fixmycampus.entity.User;
import com.fixmycampus.enums.ComplaintPriority;
import com.fixmycampus.service.AdminService;
import com.fixmycampus.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final UserService userService;

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers() {
        return ResponseEntity.ok(ApiResponse.ok("All users", adminService.getAllUsers()));
    }

    @GetMapping("/staff")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllStaff() {
        return ResponseEntity.ok(ApiResponse.ok("Maintenance staff", adminService.getAllStaff()));
    }

    @GetMapping("/complaints")
    public ResponseEntity<ApiResponse<List<ComplaintResponse>>> getAllComplaints() {
        return ResponseEntity.ok(ApiResponse.ok("All complaints", adminService.getAllComplaints()));
    }

    @GetMapping("/complaints/pending")
    public ResponseEntity<ApiResponse<List<ComplaintResponse>>> getPendingComplaints() {
        return ResponseEntity.ok(ApiResponse.ok("Pending complaints", adminService.getPendingComplaints()));
    }

    @GetMapping("/complaints/overdue")
    public ResponseEntity<ApiResponse<List<ComplaintResponse>>> getOverdueComplaints() {
        return ResponseEntity.ok(ApiResponse.ok("Overdue complaints", adminService.getOverdueComplaints()));
    }

    @PatchMapping("/complaints/{id}/priority")
    public ResponseEntity<ApiResponse<ComplaintResponse>> updatePriority(
            @PathVariable Long id,
            @RequestBody Map<String, String> body
    ) {
        ComplaintPriority priority = ComplaintPriority.valueOf(body.get("priority"));
        return ResponseEntity.ok(ApiResponse.ok("Priority updated", adminService.updatePriority(id, priority)));
    }

    @PostMapping("/complaints/{id}/approve-resolution")
    public ResponseEntity<ApiResponse<ComplaintResponse>> approveResolution(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Resolution approved and complaint closed", adminService.approveResolution(id)));
    }

    @GetMapping("/escalations")
    public ResponseEntity<ApiResponse<List<ComplaintEscalation>>> getEscalations() {
        return ResponseEntity.ok(ApiResponse.ok("Active escalations", adminService.getActiveEscalations()));
    }

    @PatchMapping("/escalations/{id}/resolve")
    public ResponseEntity<ApiResponse<ComplaintEscalation>> resolveEscalation(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User admin = userService.getByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Escalation resolved", adminService.resolveEscalation(id, admin)));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok("Admin dashboard statistics", adminService.getDashboard()));
    }

    @GetMapping("/analytics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAnalytics() {
        return ResponseEntity.ok(ApiResponse.ok("Detailed analytics", adminService.getAnalytics()));
    }
}
