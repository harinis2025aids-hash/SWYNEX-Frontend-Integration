package com.fixmycampus.controller;

import com.fixmycampus.dto.ApiResponse;
import com.fixmycampus.dto.AssignmentRequest;
import com.fixmycampus.entity.Assignment;
import com.fixmycampus.entity.User;
import com.fixmycampus.enums.AssignmentStatus;
import com.fixmycampus.service.AssignmentService;
import com.fixmycampus.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService assignmentService;
    private final UserService userService;

    @PostMapping("/api/admin/assignments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Assignment>> assignComplaint(
            @Valid @RequestBody AssignmentRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User adminUser = userService.getByEmail(userDetails.getUsername());
        Assignment created = assignmentService.assignComplaint(request, adminUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Complaint assigned to maintenance staff", created));
    }

    @GetMapping("/api/staff/assignments")
    @PreAuthorize("hasAnyRole('MAINTENANCE_STAFF', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<Assignment>>> getStaffAssignments(
            @RequestParam(required = false) AssignmentStatus status,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Assigned tasks", assignmentService.getStaffAssignments(currentUser, status)));
    }

    @PatchMapping(value = "/api/staff/assignments/{id}", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.MULTIPART_FORM_DATA_VALUE})
    @PreAuthorize("hasAnyRole('MAINTENANCE_STAFF', 'ADMIN')")
    public ResponseEntity<ApiResponse<Assignment>> updateAssignment(
            @PathVariable Long id,
            @RequestBody(required = false) AssignmentRequest bodyRequest,
            @RequestPart(value = "assignment", required = false) AssignmentRequest partRequest,
            @RequestPart(value = "proof", required = false) MultipartFile proofImage,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        AssignmentRequest payload = partRequest != null ? partRequest : (bodyRequest != null ? bodyRequest : new AssignmentRequest());
        Assignment updated = assignmentService.updateAssignment(id, payload, proofImage, currentUser);
        return ResponseEntity.ok(ApiResponse.ok("Assignment updated", updated));
    }
}
