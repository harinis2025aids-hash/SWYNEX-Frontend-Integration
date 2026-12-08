package com.fixmycampus.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class NotificationResponse {
    private Long id;
    private Long complaintId;
    private String ticketNumber;
    private String title;
    private String message;
    private boolean readStatus;
    private LocalDateTime createdAt;
}
