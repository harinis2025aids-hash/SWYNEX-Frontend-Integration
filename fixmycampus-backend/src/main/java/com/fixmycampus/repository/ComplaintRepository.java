package com.fixmycampus.repository;

import com.fixmycampus.entity.Complaint;
import com.fixmycampus.enums.ComplaintCategory;
import com.fixmycampus.enums.ComplaintPriority;
import com.fixmycampus.enums.ComplaintStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    Page<Complaint> findByReportedById(Long userId, Pageable pageable);

    List<Complaint> findByStatusInAndResolutionDeadlineBefore(List<ComplaintStatus> statuses, LocalDateTime now);

    List<Complaint> findByStatus(ComplaintStatus status);

    List<Complaint> findByLocationIdAndCategoryAndStatusNotIn(
            Long locationId, ComplaintCategory category, List<ComplaintStatus> excludedStatuses
    );

    @Query("""
            SELECT c FROM Complaint c
            WHERE (:title IS NULL OR LOWER(c.title) LIKE LOWER(CONCAT('%', :title, '%')))
              AND (:category IS NULL OR c.category = :category)
              AND (:locationId IS NULL OR c.location.id = :locationId)
              AND (:priority IS NULL OR c.priority = :priority)
              AND (:status IS NULL OR c.status = :status)
            """)
    Page<Complaint> searchAndFilter(
            @Param("title") String title,
            @Param("category") ComplaintCategory category,
            @Param("locationId") Long locationId,
            @Param("priority") ComplaintPriority priority,
            @Param("status") ComplaintStatus status,
            Pageable pageable
    );

    long countByStatus(ComplaintStatus status);
    long countByCategory(ComplaintCategory category);
    long countByAssignedDepartmentId(Long departmentId);
}
