package com.fixmycampus.service;

import com.fixmycampus.dto.AssignmentRequest;
import com.fixmycampus.entity.Assignment;
import com.fixmycampus.entity.Complaint;
import com.fixmycampus.entity.User;
import com.fixmycampus.enums.AssignmentStatus;
import com.fixmycampus.enums.ComplaintStatus;
import com.fixmycampus.enums.UserRole;
import com.fixmycampus.exception.BadRequestException;
import com.fixmycampus.exception.ResourceNotFoundException;
import com.fixmycampus.repository.AssignmentRepository;
import com.fixmycampus.repository.ComplaintRepository;
import com.fixmycampus.repository.UserRepository;
import com.fixmycampus.util.FileStorageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final ComplaintRepository complaintRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final FileStorageUtil fileStorageUtil;

    @Transactional
    public Assignment assignComplaint(AssignmentRequest request, User adminUser) {
        Complaint complaint = complaintRepository.findById(request.getComplaintId())
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found with id: " + request.getComplaintId()));
        User staff = userRepository.findById(request.getStaffId())
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found with id: " + request.getStaffId()));

        if (staff.getRole() != UserRole.MAINTENANCE_STAFF) {
            throw new BadRequestException("Target user must have MAINTENANCE_STAFF role");
        }

        Assignment assignment = Assignment.builder()
                .complaint(complaint)
                .staff(staff)
                .assignedBy(adminUser)
                .status(AssignmentStatus.ASSIGNED)
                .progressNotes(request.getProgressNotes())
                .build();

        complaint.setStatus(ComplaintStatus.ASSIGNED);
        complaintRepository.save(complaint);

        Assignment saved = assignmentRepository.save(assignment);
        notificationService.createNotification(
                staff, complaint,
                "New Task Assigned: " + complaint.getTicketNumber(),
                "You have been assigned complaint: " + complaint.getTitle()
        );
        notificationService.createNotification(
                complaint.getReportedBy(), complaint,
                "Complaint Assigned: " + complaint.getTicketNumber(),
                "Assigned to maintenance staff: " + staff.getFullName()
        );
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Assignment> getStaffAssignments(User currentUser, AssignmentStatus statusFilter) {
        if (currentUser.getRole() == UserRole.ADMIN) {
            return assignmentRepository.findAll();
        }
        if (statusFilter != null) {
            return assignmentRepository.findByStaffIdAndStatusOrderByCreatedAtDesc(currentUser.getId(), statusFilter);
        }
        return assignmentRepository.findByStaffIdOrderByCreatedAtDesc(currentUser.getId());
    }

    @Transactional
    public Assignment updateAssignment(Long assignmentId, AssignmentRequest request, MultipartFile proofImage, User currentUser) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found with id: " + assignmentId));

        if (currentUser.getRole() != UserRole.ADMIN && !assignment.getStaff().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You can only update assignments assigned to you");
        }

        if (request.getStatus() != null) {
            assignment.setStatus(request.getStatus());
            Complaint complaint = assignment.getComplaint();
            if (request.getStatus() == AssignmentStatus.ACCEPTED) {
                assignment.setAcceptedAt(LocalDateTime.now());
                complaint.setStatus(ComplaintStatus.IN_PROGRESS);
            } else if (request.getStatus() == AssignmentStatus.IN_PROGRESS) {
                complaint.setStatus(ComplaintStatus.IN_PROGRESS);
            } else if (request.getStatus() == AssignmentStatus.COMPLETED) {
                assignment.setCompletedAt(LocalDateTime.now());
                complaint.setStatus(ComplaintStatus.RESOLVED_PENDING_VERIFICATION);
                complaint.setResolvedAt(LocalDateTime.now());
            } else if (request.getStatus() == AssignmentStatus.REJECTED) {
                complaint.setStatus(ComplaintStatus.OPEN);
            }
            complaintRepository.save(complaint);
        }

        if (request.getProgressNotes() != null) {
            assignment.setProgressNotes(request.getProgressNotes());
        }
        if (request.getResolutionNotes() != null) {
            assignment.setResolutionNotes(request.getResolutionNotes());
        }
        if (proofImage != null && !proofImage.isEmpty()) {
            String proofPath = fileStorageUtil.storeFile(proofImage, "proofs");
            assignment.setProofImagePath(proofPath);
        }

        return assignmentRepository.save(assignment);
    }
}
