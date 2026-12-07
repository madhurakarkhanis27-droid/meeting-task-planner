package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.dto.ApiResponse;
import com.meetingtaskpanner_backend.dto.DepartmentDTO;
import com.meetingtaskpanner_backend.service.DepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
@Tag(name = "Department Management", description = "Endpoints for reading and managing departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    @Operation(summary = "Get all departments", description = "Fetch the full department master list")
    public ResponseEntity<ApiResponse<List<DepartmentDTO>>> getAllDepartments() {
        return ResponseEntity.ok(ApiResponse.success(
                "Departments fetched successfully",
                departmentService.getAllDepartments()
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANIZER', 'COLLECTOR')")
    @Operation(summary = "Create department", description = "Create a new department if it does not already exist")
    public ResponseEntity<ApiResponse<DepartmentDTO>> createDepartment(@RequestBody DepartmentDTO request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Department created successfully",
                departmentService.createDepartment(request)
        ));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'COLLECTOR')")
    @Operation(summary = "Update department", description = "Rename an existing department")
    public ResponseEntity<ApiResponse<DepartmentDTO>> updateDepartment(
            @PathVariable("id") Long id,
            @RequestBody DepartmentDTO request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Department updated successfully",
                departmentService.updateDepartment(id, request)
        ));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'COLLECTOR')")
    @Operation(summary = "Delete department", description = "Delete a department when it is not linked to meetings or employees")
    public ResponseEntity<ApiResponse<Void>> deleteDepartment(@PathVariable("id") Long id) {
        departmentService.deleteDepartment(id);
        return ResponseEntity.ok(ApiResponse.success(
                "Department deleted successfully",
                null
        ));
    }
}
