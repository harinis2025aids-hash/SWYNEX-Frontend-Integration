package com.fixmycampus.dto;

import com.fixmycampus.enums.AssignmentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssignmentRequest {
    @NotNull(message = "Complaint ID is required")
    private Long complaintId;

    @NotNull(message = "Staff ID is required")
    private Long staffId;

    private AssignmentStatus status;
    private String progressNotes;
    private String resolutionNotes;
}
