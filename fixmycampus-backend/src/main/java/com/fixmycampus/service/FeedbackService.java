package com.fixmycampus.service;

import com.fixmycampus.dto.FeedbackRequest;
import com.fixmycampus.entity.Complaint;
import com.fixmycampus.entity.Feedback;
import com.fixmycampus.entity.User;
import com.fixmycampus.enums.ComplaintStatus;
import com.fixmycampus.exception.BadRequestException;
import com.fixmycampus.exception.ResourceNotFoundException;
import com.fixmycampus.repository.ComplaintRepository;
import com.fixmycampus.repository.FeedbackRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final ComplaintRepository complaintRepository;

    @Transactional
    public Feedback submitFeedback(Long complaintId, FeedbackRequest request, User currentUser) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found with id: " + complaintId));
        if (!complaint.getReportedBy().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Only the complaint reporter can submit feedback");
        }
        if (feedbackRepository.existsByComplaintId(complaintId)) {
            throw new BadRequestException("Feedback has already been submitted for this complaint");
        }

        Feedback feedback = Feedback.builder()
                .complaint(complaint)
                .submittedBy(currentUser)
                .rating(request.getRating())
                .comment(request.getComment())
                .verifiedResolution(request.isVerifiedResolution())
                .build();

        if (request.isVerifiedResolution()) {
            complaint.setStatus(ComplaintStatus.CLOSED);
            complaint.setClosedAt(LocalDateTime.now());
            complaintRepository.save(complaint);
        }

        return feedbackRepository.save(feedback);
    }

    @Transactional
    public Complaint verifyResolution(Long complaintId, User currentUser) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found with id: " + complaintId));
        if (!complaint.getReportedBy().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Only the complaint reporter can verify resolution");
        }
        complaint.setStatus(ComplaintStatus.CLOSED);
        complaint.setClosedAt(LocalDateTime.now());
        return complaintRepository.save(complaint);
    }

    @Transactional
    public Complaint reopenComplaint(Long complaintId, String reason, User currentUser) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found with id: " + complaintId));
        if (!complaint.getReportedBy().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Only the complaint reporter can reopen this complaint");
        }
        complaint.setStatus(ComplaintStatus.OPEN);
        complaint.setResolvedAt(null);
        complaint.setClosedAt(null);
        return complaintRepository.save(complaint);
    }
}
