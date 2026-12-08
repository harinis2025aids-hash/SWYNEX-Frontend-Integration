package com.fixmycampus.controller;

import com.fixmycampus.dto.ApiResponse;
import com.fixmycampus.dto.ComplaintResponse;
import com.fixmycampus.dto.FeedbackRequest;
import com.fixmycampus.entity.Complaint;
import com.fixmycampus.entity.Feedback;
import com.fixmycampus.entity.User;
import com.fixmycampus.service.ComplaintService;
import com.fixmycampus.service.FeedbackService;
import com.fixmycampus.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/complaints/{id}")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;
    private final ComplaintService complaintService;
    private final UserService userService;

    @PostMapping("/feedback")
    public ResponseEntity<ApiResponse<Feedback>> submitFeedback(
            @PathVariable Long id,
            @Valid @RequestBody FeedbackRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        Feedback feedback = feedbackService.submitFeedback(id, request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Feedback submitted", feedback));
    }

    @PostMapping("/verify-resolution")
    public ResponseEntity<ApiResponse<ComplaintResponse>> verifyResolution(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        Complaint updated = feedbackService.verifyResolution(id, currentUser);
        return ResponseEntity.ok(ApiResponse.ok("Resolution verified", complaintService.toResponse(updated, List.of())));
    }

    @PostMapping("/reopen")
    public ResponseEntity<ApiResponse<ComplaintResponse>> reopenComplaint(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        User currentUser = userService.getByEmail(userDetails.getUsername());
        String reason = body != null ? body.get("reason") : null;
        Complaint updated = feedbackService.reopenComplaint(id, reason, currentUser);
        return ResponseEntity.ok(ApiResponse.ok("Complaint reopened", complaintService.toResponse(updated, List.of())));
    }
}
