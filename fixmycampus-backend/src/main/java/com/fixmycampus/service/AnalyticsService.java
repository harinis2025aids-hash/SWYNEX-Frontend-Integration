package com.fixmycampus.service;

import com.fixmycampus.enums.AssignmentStatus;
import com.fixmycampus.enums.ComplaintCategory;
import com.fixmycampus.enums.ComplaintStatus;
import com.fixmycampus.enums.UserRole;
import com.fixmycampus.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final ComplaintRepository complaintRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final AssignmentRepository assignmentRepository;

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalComplaints", complaintRepository.count());
        stats.put("openComplaints", complaintRepository.countByStatus(ComplaintStatus.OPEN));
        stats.put("assignedComplaints", complaintRepository.countByStatus(ComplaintStatus.ASSIGNED));
        stats.put("inProgressComplaints", complaintRepository.countByStatus(ComplaintStatus.IN_PROGRESS));
        stats.put("resolvedComplaints", complaintRepository.countByStatus(ComplaintStatus.RESOLVED));
        stats.put("closedComplaints", complaintRepository.countByStatus(ComplaintStatus.CLOSED));
        stats.put("escalatedComplaints", complaintRepository.countByStatus(ComplaintStatus.ESCALATED));
        stats.put("totalUsers", userRepository.count());
        stats.put("totalStaff", userRepository.countByRole(UserRole.MAINTENANCE_STAFF));
        return stats;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDetailedAnalytics() {
        Map<String, Object> analytics = new LinkedHashMap<>();

        Map<ComplaintCategory, Long> byCategory = new EnumMap<>(ComplaintCategory.class);
        for (ComplaintCategory cat : ComplaintCategory.values()) {
            byCategory.put(cat, complaintRepository.countByCategory(cat));
        }
        analytics.put("complaintsByCategory", byCategory);

        Map<String, Long> byDepartment = new LinkedHashMap<>();
        departmentRepository.findAll().forEach(dept ->
                byDepartment.put(dept.getName(), complaintRepository.countByAssignedDepartmentId(dept.getId()))
        );
        analytics.put("complaintsByDepartment", byDepartment);

        List<Map<String, Object>> staffStats = userRepository.findByRole(UserRole.MAINTENANCE_STAFF).stream()
                .map(staff -> {
                    Map<String, Object> s = new LinkedHashMap<>();
                    s.put("staffId", staff.getId());
                    s.put("name", staff.getFullName());
                    s.put("totalAssignments", assignmentRepository.countByStaffId(staff.getId()));
                    s.put("completedAssignments", assignmentRepository.countByStaffIdAndStatus(
                            staff.getId(), AssignmentStatus.COMPLETED
                    ));
                    return s;
                })
                .toList();
        analytics.put("staffPerformance", staffStats);

        return analytics;
    }
}
