package com.fixmycampus.controller;

import com.fixmycampus.dto.ApiResponse;
import com.fixmycampus.dto.ComplaintRequest;
import com.fixmycampus.dto.ComplaintResponse;
import com.fixmycampus.entity.ComplaintHistory;
import com.fixmycampus.entity.User;
import com.fixmycampus.enums.ComplaintCategory;
import com.fixmycampus.enums.ComplaintPriority;
import com.fixmycampus.enums.ComplaintStatus;
import com.fixmycampus.service.ComplaintService;
import com.fixmycampus.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/complaints")
@RequiredArgsConstructor
public class ComplaintController {

    private final ComplaintService complaintService;
    private final UserService userService;

    @PostMapping(consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<ApiResponse<ComplaintResponse>> createComplaint(
            @Valid @RequestPart(value = "complaint", required = false) ComplaintRequest partRequest,
            @RequestBody(required = false) ComplaintRequest bodyRequest,
            @RequestPart(value = "image", required = false) MultipartFile image,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        ComplaintRequest payload = partRequest != null ? partRequest : bodyRequest;
        ComplaintResponse created = complaintService.createComplaint(payload, image, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Complaint submitted successfully", created));
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ComplaintResponse>> uploadImage(
            @PathVariable Long id,
            @RequestPart("image") MultipartFile image,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Image uploaded", complaintService.uploadComplaintImage(id, image, currentUser)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ComplaintResponse>>> getComplaints(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) ComplaintCategory category,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) ComplaintPriority priority,
            @RequestParam(required = false) ComplaintStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        Page<ComplaintResponse> page = complaintService.getComplaints(
                title, category, locationId, priority, status, pageable, currentUser
        );
        return ResponseEntity.ok(ApiResponse.ok("Complaints retrieved", page));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<Page<ComplaintResponse>>> getMyComplaints(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("My complaints", complaintService.getMyComplaints(currentUser, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ComplaintResponse>> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Complaint details", complaintService.getComplaintById(id, currentUser)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ComplaintResponse>> updateComplaint(
            @PathVariable Long id,
            @Valid @RequestBody ComplaintRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Complaint updated", complaintService.updateComplaint(id, request, currentUser)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<ComplaintResponse>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        ComplaintStatus newStatus = ComplaintStatus.valueOf(body.get("status"));
        String remarks = body.get("remarks");
        return ResponseEntity.ok(ApiResponse.ok("Status updated", complaintService.updateStatus(id, newStatus, remarks, currentUser)));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponse<List<ComplaintHistory>>> getHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Complaint history", complaintService.getHistory(id, currentUser)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> cancelComplaint(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        complaintService.cancelComplaint(id, currentUser);
        return ResponseEntity.ok(ApiResponse.ok("Complaint cancelled", null));
    }
}
