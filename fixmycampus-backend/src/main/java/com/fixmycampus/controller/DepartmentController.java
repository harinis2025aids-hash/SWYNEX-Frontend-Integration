package com.fixmycampus.controller;

import com.fixmycampus.dto.ApiResponse;
import com.fixmycampus.entity.Department;
import com.fixmycampus.exception.ResourceNotFoundException;
import com.fixmycampus.repository.DepartmentRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentRepository departmentRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Department>>> getAllDepartments() {
        return ResponseEntity.ok(ApiResponse.ok("Departments", departmentRepository.findAll()));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Department>> createDepartment(@Valid @RequestBody Department department) {
        Department saved = departmentRepository.save(department);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Department created", saved));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Department>> updateDepartment(@PathVariable Long id, @Valid @RequestBody Department updated) {
        Department existing = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
        existing.setName(updated.getName());
        existing.setDescription(updated.getDescription());
        if (updated.getDefaultSlaHours() != null) {
            existing.setDefaultSlaHours(updated.getDefaultSlaHours());
        }
        existing.setActive(updated.isActive());
        return ResponseEntity.ok(ApiResponse.ok("Department updated", departmentRepository.save(existing)));
    }
}
