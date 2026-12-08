package com.fixmycampus.service;

import com.fixmycampus.dto.ComplaintRequest;
import com.fixmycampus.dto.ComplaintResponse;
import com.fixmycampus.entity.*;
import com.fixmycampus.enums.ComplaintCategory;
import com.fixmycampus.enums.ComplaintPriority;
import com.fixmycampus.enums.ComplaintStatus;
import com.fixmycampus.enums.UserRole;
import com.fixmycampus.exception.BadRequestException;
import com.fixmycampus.exception.ResourceNotFoundException;
import com.fixmycampus.repository.*;
import com.fixmycampus.util.FileStorageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final LocationRepository locationRepository;
    private final DepartmentRepository departmentRepository;
    private final ComplaintHistoryRepository historyRepository;
    private final ComplaintEscalationRepository escalationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final FileStorageUtil fileStorageUtil;

    @Transactional
    public ComplaintResponse createComplaint(ComplaintRequest request, MultipartFile image, User reporter) {
        Location location = resolveLocation(request);
        Department department = resolveDepartment(request);
        ComplaintPriority priority = request.getPriority() != null
                ? request.getPriority()
                : classifyPriorityByRules(request.getTitle(), request.getDescription(), request.getCategory());

        int slaHours = department != null && department.getDefaultSlaHours() != null
                ? department.getDefaultSlaHours()
                : defaultSlaForPriority(priority);

        String imagePath = null;
        if (image != null && !image.isEmpty()) {
            imagePath = fileStorageUtil.storeFile(image, "complaints");
        }

        String ticketNumber = "FMC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);

        Complaint complaint = Complaint.builder()
                .ticketNumber(ticketNumber)
                .title(request.getTitle())
                .description(request.getDescription())
                .category(request.getCategory())
                .priority(priority)
                .status(ComplaintStatus.OPEN)
                .imagePath(imagePath)
                .location(location)
                .reportedBy(reporter)
                .assignedDepartment(department)
                .resolutionDeadline(LocalDateTime.now().plusHours(slaHours))
                .build();

        Complaint saved = complaintRepository.save(complaint);
        recordHistory(saved, null, ComplaintStatus.OPEN, reporter, "Complaint created");

        userRepository.findByRole(UserRole.ADMIN).forEach(admin ->
                notificationService.createNotification(
                        admin, saved,
                        "New Complaint: " + saved.getTicketNumber(),
                        "Reported by " + reporter.getFullName() + " - " + saved.getTitle()
                )
        );

        List<String> duplicates = findDuplicateSuggestions(saved);
        return toResponse(saved, duplicates);
    }

    @Transactional
    public ComplaintResponse uploadComplaintImage(Long complaintId, MultipartFile image, User currentUser) {
        Complaint complaint = getComplaintEntity(complaintId);
        validateOwnerOrAdmin(complaint, currentUser);
        String path = fileStorageUtil.storeFile(image, "complaints");
        complaint.setImagePath(path);
        return toResponse(complaintRepository.save(complaint), List.of());
    }

    @Transactional(readOnly = true)
    public Page<ComplaintResponse> getComplaints(
            String title, ComplaintCategory category, Long locationId,
            ComplaintPriority priority, ComplaintStatus status, Pageable pageable, User currentUser
    ) {
        if (currentUser.getRole() == UserRole.ADMIN || currentUser.getRole() == UserRole.MAINTENANCE_STAFF) {
            return complaintRepository.searchAndFilter(title, category, locationId, priority, status, pageable)
                    .map(c -> toResponse(c, List.of()));
        }
        return complaintRepository.findByReportedById(currentUser.getId(), pageable)
                .map(c -> toResponse(c, List.of()));
    }

    @Transactional(readOnly = true)
    public Page<ComplaintResponse> getMyComplaints(User currentUser, Pageable pageable) {
        return complaintRepository.findByReportedById(currentUser.getId(), pageable)
                .map(c -> toResponse(c, List.of()));
    }

    @Transactional(readOnly = true)
    public ComplaintResponse getComplaintById(Long id, User currentUser) {
        Complaint complaint = getComplaintEntity(id);
        validateOwnerOrStaffOrAdmin(complaint, currentUser);
        return toResponse(complaint, findDuplicateSuggestions(complaint));
    }

    @Transactional
    public ComplaintResponse updateComplaint(Long id, ComplaintRequest request, User currentUser) {
        Complaint complaint = getComplaintEntity(id);
        validateOwnerOrAdmin(complaint, currentUser);

        if (complaint.getStatus() == ComplaintStatus.CLOSED || complaint.getStatus() == ComplaintStatus.CANCELLED) {
            throw new BadRequestException("Cannot update a closed or cancelled complaint");
        }

        complaint.setTitle(request.getTitle());
        complaint.setDescription(request.getDescription());
        complaint.setCategory(request.getCategory());
        if (request.getPriority() != null) {
            complaint.setPriority(request.getPriority());
        }
        if (request.getLocationId() != null || request.getQrCodeToken() != null) {
            complaint.setLocation(resolveLocation(request));
        }
        if (request.getDepartmentId() != null) {
            complaint.setAssignedDepartment(resolveDepartment(request));
        }

        Complaint saved = complaintRepository.save(complaint);
        recordHistory(saved, saved.getStatus(), saved.getStatus(), currentUser, "Complaint details updated");
        return toResponse(saved, List.of());
    }

    @Transactional
    public ComplaintResponse updateStatus(Long id, ComplaintStatus newStatus, String remarks, User currentUser) {
        Complaint complaint = getComplaintEntity(id);
        validateOwnerOrStaffOrAdmin(complaint, currentUser);

        ComplaintStatus oldStatus = complaint.getStatus();
        complaint.setStatus(newStatus);
        if (newStatus == ComplaintStatus.RESOLVED || newStatus == ComplaintStatus.RESOLVED_PENDING_VERIFICATION) {
            complaint.setResolvedAt(LocalDateTime.now());
        } else if (newStatus == ComplaintStatus.CLOSED) {
            complaint.setClosedAt(LocalDateTime.now());
        }

        Complaint saved = complaintRepository.save(complaint);
        recordHistory(saved, oldStatus, newStatus, currentUser, remarks != null ? remarks : "Status updated");

        notificationService.createNotification(
                complaint.getReportedBy(), saved,
                "Status Update: " + saved.getTicketNumber(),
                "Complaint status changed from " + oldStatus + " to " + newStatus
        );

        return toResponse(saved, List.of());
    }

    @Transactional
    public void cancelComplaint(Long id, User currentUser) {
        Complaint complaint = getComplaintEntity(id);
        validateOwnerOrAdmin(complaint, currentUser);
        ComplaintStatus oldStatus = complaint.getStatus();
        complaint.setStatus(ComplaintStatus.CANCELLED);
        complaintRepository.save(complaint);
        recordHistory(complaint, oldStatus, ComplaintStatus.CANCELLED, currentUser, "Complaint cancelled");
    }

    @Transactional(readOnly = true)
    public List<ComplaintHistory> getHistory(Long complaintId, User currentUser) {
        Complaint complaint = getComplaintEntity(complaintId);
        validateOwnerOrStaffOrAdmin(complaint, currentUser);
        return historyRepository.findByComplaintIdOrderByCreatedAtAsc(complaintId);
    }

    @Scheduled(fixedDelayString = "${app.sla.check-interval-ms:900000}")
    @Transactional
    public void monitorSlaAndEscalate() {
        List<ComplaintStatus> activeStatuses = List.of(
                ComplaintStatus.OPEN, ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS
        );
        List<Complaint> overdue = complaintRepository.findByStatusInAndResolutionDeadlineBefore(
                activeStatuses, LocalDateTime.now()
        );

        for (Complaint complaint : overdue) {
            ComplaintStatus prev = complaint.getStatus();
            complaint.setStatus(ComplaintStatus.ESCALATED);
            if (complaint.getPriority() == ComplaintPriority.LOW) {
                complaint.setPriority(ComplaintPriority.MEDIUM);
            } else if (complaint.getPriority() == ComplaintPriority.MEDIUM) {
                complaint.setPriority(ComplaintPriority.HIGH);
            } else {
                complaint.setPriority(ComplaintPriority.CRITICAL);
            }
            complaintRepository.save(complaint);

            if (!escalationRepository.existsByComplaintIdAndResolvedFalse(complaint.getId())) {
                ComplaintEscalation escalation = ComplaintEscalation.builder()
                        .complaint(complaint)
                        .reason("SLA resolution deadline exceeded at " + complaint.getResolutionDeadline())
                        .escalationLevel(1)
                        .resolved(false)
                        .build();
                escalationRepository.save(escalation);
            }

            recordHistory(complaint, prev, ComplaintStatus.ESCALATED, null, "Automatic SLA escalation triggered");

            userRepository.findByRole(UserRole.ADMIN).forEach(admin ->
                    notificationService.createNotification(
                            admin, complaint,
                            "SLA Escalation: " + complaint.getTicketNumber(),
                            "Complaint '" + complaint.getTitle() + "' exceeded SLA deadline and was escalated."
                    )
            );
        }
    }

    public Complaint getComplaintEntity(Long id) {
        return complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found with id: " + id));
    }

    private void recordHistory(Complaint complaint, ComplaintStatus prev, ComplaintStatus next, User actor, String remarks) {
        historyRepository.save(ComplaintHistory.builder()
                .complaint(complaint)
                .previousStatus(prev)
                .newStatus(next)
                .changedBy(actor)
                .remarks(remarks)
                .build());
    }

    private ComplaintPriority classifyPriorityByRules(String title, String description, ComplaintCategory category) {
        String combined = ((title != null ? title : "") + " " + (description != null ? description : "")).toLowerCase(Locale.ROOT);
        if (combined.contains("spark") || combined.contains("fire") || combined.contains("flood")
                || combined.contains("exposed wire") || combined.contains("gas") || combined.contains("urgent")
                || combined.contains("emergency") || (category == ComplaintCategory.ELECTRICAL && combined.contains("short"))) {
            return ComplaintPriority.CRITICAL;
        }
        if (combined.contains("leak") || combined.contains("broken") || combined.contains("no water")
                || combined.contains("power outage") || category == ComplaintCategory.PLUMBING) {
            return ComplaintPriority.HIGH;
        }
        if (category == ComplaintCategory.FURNITURE || category == ComplaintCategory.SANITATION) {
            return ComplaintPriority.MEDIUM;
        }
        return ComplaintPriority.LOW;
    }

    private int defaultSlaForPriority(ComplaintPriority priority) {
        return switch (priority) {
            case CRITICAL -> 6;
            case HIGH -> 24;
            case MEDIUM -> 48;
            case LOW -> 72;
        };
    }

    private List<String> findDuplicateSuggestions(Complaint complaint) {
        if (complaint.getLocation() == null) {
            return List.of();
        }
        List<ComplaintStatus> excluded = List.of(ComplaintStatus.CLOSED, ComplaintStatus.CANCELLED);
        return complaintRepository.findByLocationIdAndCategoryAndStatusNotIn(
                        complaint.getLocation().getId(), complaint.getCategory(), excluded
                ).stream()
                .filter(other -> !other.getId().equals(complaint.getId()))
                .limit(5)
                .map(other -> other.getTicketNumber() + " - " + other.getTitle() + " (" + other.getStatus() + ")")
                .toList();
    }

    private Location resolveLocation(ComplaintRequest request) {
        if (request.getQrCodeToken() != null && !request.getQrCodeToken().isBlank()) {
            return locationRepository.findByQrCodeToken(request.getQrCodeToken().trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Location not found for QR token: " + request.getQrCodeToken()));
        }
        if (request.getLocationId() != null) {
            return locationRepository.findById(request.getLocationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Location not found with id: " + request.getLocationId()));
        }
        return null;
    }

    private Department resolveDepartment(ComplaintRequest request) {
        if (request.getDepartmentId() != null) {
            return departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + request.getDepartmentId()));
        }
        return null;
    }

    private void validateOwnerOrAdmin(Complaint complaint, User currentUser) {
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;
        boolean isOwner = complaint.getReportedBy().getId().equals(currentUser.getId());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("You do not have permission to modify this complaint");
        }
    }

    private void validateOwnerOrStaffOrAdmin(Complaint complaint, User currentUser) {
        if (currentUser.getRole() == UserRole.ADMIN || currentUser.getRole() == UserRole.MAINTENANCE_STAFF) {
            return;
        }
        if (!complaint.getReportedBy().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You are not authorized to view this complaint");
        }
    }

    public ComplaintResponse toResponse(Complaint c, List<String> duplicates) {
        String locSummary = null;
        if (c.getLocation() != null) {
            locSummary = c.getLocation().getBuildingName()
                    + (c.getLocation().getFloor() != null ? ", Floor " + c.getLocation().getFloor() : "")
                    + (c.getLocation().getRoomOrArea() != null ? " - " + c.getLocation().getRoomOrArea() : "");
        }
        return ComplaintResponse.builder()
                .id(c.getId())
                .ticketNumber(c.getTicketNumber())
                .title(c.getTitle())
                .description(c.getDescription())
                .category(c.getCategory())
                .priority(c.getPriority())
                .status(c.getStatus())
                .imagePath(c.getImagePath())
                .locationId(c.getLocation() != null ? c.getLocation().getId() : null)
                .locationSummary(locSummary)
                .reportedById(c.getReportedBy().getId())
                .reportedByName(c.getReportedBy().getFullName())
                .assignedDepartmentId(c.getAssignedDepartment() != null ? c.getAssignedDepartment().getId() : null)
                .assignedDepartmentName(c.getAssignedDepartment() != null ? c.getAssignedDepartment().getName() : null)
                .resolutionDeadline(c.getResolutionDeadline())
                .resolvedAt(c.getResolvedAt())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .duplicateSuggestions(duplicates)
                .build();
    }
}
