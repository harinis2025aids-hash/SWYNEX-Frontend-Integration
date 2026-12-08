package com.fixmycampus.service;

import com.fixmycampus.dto.NotificationResponse;
import com.fixmycampus.entity.Complaint;
import com.fixmycampus.entity.Notification;
import com.fixmycampus.entity.User;
import com.fixmycampus.exception.ResourceNotFoundException;
import com.fixmycampus.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Transactional
    public void createNotification(User recipient, Complaint complaint, String title, String message) {
        Notification notification = Notification.builder()
                .recipient(recipient)
                .complaint(complaint)
                .title(title)
                .message(message)
                .readStatus(false)
                .build();
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getUserNotifications(User currentUser) {
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(currentUser.getId())
                .stream()
                .map(n -> NotificationResponse.builder()
                        .id(n.getId())
                        .complaintId(n.getComplaint() != null ? n.getComplaint().getId() : null)
                        .ticketNumber(n.getComplaint() != null ? n.getComplaint().getTicketNumber() : null)
                        .title(n.getTitle())
                        .message(n.getMessage())
                        .readStatus(n.isReadStatus())
                        .createdAt(n.getCreatedAt())
                        .build())
                .toList();
    }

    @Transactional
    public NotificationResponse markAsRead(Long notificationId, User currentUser) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));
        if (!notification.getRecipient().getId().equals(currentUser.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("Cannot modify another user's notification");
        }
        notification.setReadStatus(true);
        Notification saved = notificationRepository.save(notification);
        return NotificationResponse.builder()
                .id(saved.getId())
                .complaintId(saved.getComplaint() != null ? saved.getComplaint().getId() : null)
                .ticketNumber(saved.getComplaint() != null ? saved.getComplaint().getTicketNumber() : null)
                .title(saved.getTitle())
                .message(saved.getMessage())
                .readStatus(saved.isReadStatus())
                .createdAt(saved.getCreatedAt())
                .build();
    }
}
