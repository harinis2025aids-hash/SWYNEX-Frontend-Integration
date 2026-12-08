package com.fixmycampus.repository;

import com.fixmycampus.entity.ComplaintEscalation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComplaintEscalationRepository extends JpaRepository<ComplaintEscalation, Long> {
    List<ComplaintEscalation> findByResolvedFalseOrderByCreatedAtDesc();
    boolean existsByComplaintIdAndResolvedFalse(Long complaintId);
}
