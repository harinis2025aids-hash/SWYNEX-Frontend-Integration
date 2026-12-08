package com.fixmycampus.repository;

import com.fixmycampus.entity.Assignment;
import com.fixmycampus.enums.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByStaffIdOrderByCreatedAtDesc(Long staffId);
    List<Assignment> findByStaffIdAndStatusOrderByCreatedAtDesc(Long staffId, AssignmentStatus status);
    List<Assignment> findByComplaintIdOrderByCreatedAtDesc(Long complaintId);
    Optional<Assignment> findTopByComplaintIdOrderByCreatedAtDesc(Long complaintId);
    long countByStaffIdAndStatus(Long staffId, AssignmentStatus status);
    long countByStaffId(Long staffId);
}
