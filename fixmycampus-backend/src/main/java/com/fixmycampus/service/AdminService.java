package com.fixmycampus.service;

import com.fixmycampus.dto.ComplaintResponse;
import com.fixmycampus.dto.UserResponse;
import com.fixmycampus.entity.*;
import com.fixmycampus.enums.ComplaintPriority;
import com.fixmycampus.enums.ComplaintStatus;
import com.fixmycampus.exception.ResourceNotFoundException;
import com.fixmycampus.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserService userService;
    private final ComplaintRepository complaintRepository;
    private final ComplaintService complaintService;
    private final ComplaintEscalationRepository escalationRepository;
    private final AnalyticsService analyticsService;

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userService.getAllUsers();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllStaff() {
        return userService.getAllStaff();
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> getAllComplaints() {
        return complaintRepository.findAll().stream()
                .map(c -> complaintService.toResponse(c, List.of()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> getPendingComplaints() {
        return complaintRepository.findByStatus(ComplaintStatus.OPEN).stream()
                .map(c -> complaintService.toResponse(c, List.of()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> getOverdueComplaints() {
        List<ComplaintStatus> active = List.of(
                ComplaintStatus.OPEN, ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS, ComplaintStatus.ESCALATED
        );
        return complaintRepository.findByStatusInAndResolutionDeadlineBefore(active, LocalDateTime.now()).stream()
                .map(c -> complaintService.toResponse(c, List.of()))
                .toList();
    }

    @Transactional
    public ComplaintResponse updatePriority(Long complaintId, ComplaintPriority priority) {
        Complaint complaint = complaintService.getComplaintEntity(complaintId);
        complaint.setPriority(priority);
        return complaintService.toResponse(complaintRepository.save(complaint), List.of());
    }

    @Transactional
    public ComplaintResponse approveResolution(Long complaintId) {
        Complaint complaint = complaintService.getComplaintEntity(complaintId);
        complaint.setStatus(ComplaintStatus.CLOSED);
        complaint.setClosedAt(LocalDateTime.now());
        return complaintService.toResponse(complaintRepository.save(complaint), List.of());
    }

    @Transactional(readOnly = true)
    public List<ComplaintEscalation> getActiveEscalations() {
        return escalationRepository.findByResolvedFalseOrderByCreatedAtDesc();
    }

    @Transactional
    public ComplaintEscalation resolveEscalation(Long escalationId, User adminUser) {
        ComplaintEscalation escalation = escalationRepository.findById(escalationId)
                .orElseThrow(() -> new ResourceNotFoundException("Escalation not found with id: " + escalationId));
        escalation.setResolved(true);
        escalation.setResolvedBy(adminUser);
        escalation.setResolvedAt(LocalDateTime.now());
        return escalationRepository.save(escalation);
    }

    public Map<String, Object> getDashboard() {
        return analyticsService.getDashboardStats();
    }

    public Map<String, Object> getAnalytics() {
        return analyticsService.getDetailedAnalytics();
    }
}
