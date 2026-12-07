
package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.dto.WorkloadSummaryDTO;
import com.meetingtaskpanner_backend.service.WorkloadService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workload")
public class WorkloadController {

    private final WorkloadService workloadService;

    public WorkloadController(WorkloadService workloadService) {
        this.workloadService = workloadService;
    }

    // Get workload summary for all employees.
    // Only privileged workforce-management roles can access this.
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER', 'COLLECTOR', 'PROJECT_MANAGER', 'HOD')")
    public ResponseEntity<List<WorkloadSummaryDTO>> getWorkloadSummary() {

        List<WorkloadSummaryDTO> workload =
                workloadService.getWorkloadSummary();

        return ResponseEntity.ok(workload);
    }
}
