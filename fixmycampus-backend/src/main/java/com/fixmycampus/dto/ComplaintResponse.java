package com.fixmycampus.dto;

import com.fixmycampus.enums.ComplaintCategory;
import com.fixmycampus.enums.ComplaintPriority;
import com.fixmycampus.enums.ComplaintStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ComplaintResponse {
    private Long id;
    private String ticketNumber;
    private String title;
    private String description;
    private ComplaintCategory category;
    private ComplaintPriority priority;
    private ComplaintStatus status;
    private String imagePath;
    private Long locationId;
    private String locationSummary;
    private Long reportedById;
    private String reportedByName;
    private Long assignedDepartmentId;
    private String assignedDepartmentName;
    private LocalDateTime resolutionDeadline;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<String> duplicateSuggestions;
}
