package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.dto.AuthResponse;
import com.meetingtaskpanner_backend.dto.dashboard.CollectorDashboardDTO;
import com.meetingtaskpanner_backend.dto.dashboard.EmployeeDashboardDTO;
import com.meetingtaskpanner_backend.dto.dashboard.OrganizerDashboardDTO;
import com.meetingtaskpanner_backend.service.AnalyticsService;
import com.meetingtaskpanner_backend.service.AuthService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Analytics & Dashboard", description = "Endpoints for fetching dashboard metrics and reports")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final AuthService authService;

    public AnalyticsController(AnalyticsService analyticsService, AuthService authService) {
        this.analyticsService = analyticsService;
        this.authService = authService;
    }

    @GetMapping("/collector")
    @PreAuthorize("hasAnyRole('COLLECTOR', 'ORGANIZER')")
    @Operation(summary = "Get Collector Dashboard", description = "Fetch metrics and data for the Collector/Registry dashboard")
    public ResponseEntity<CollectorDashboardDTO> getCollectorDashboard() {
        return ResponseEntity.ok(analyticsService.getCollectorData());
    }

    @GetMapping("/organizer")
    @PreAuthorize("hasRole('ORGANIZER')")
    @Operation(summary = "Get Organizer Dashboard", description = "Fetch metrics and data for the Organizer dashboard")
    public ResponseEntity<OrganizerDashboardDTO> getOrganizerDashboard() {
        AuthResponse.UserData currentUser = authService.getCurrentUser();
        return ResponseEntity.ok(analyticsService.getOrganizerData(currentUser.getId()));
    }

    @GetMapping("/employee")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Get Employee Dashboard", description = "Fetch metrics and data for the Employee dashboard")
    public ResponseEntity<EmployeeDashboardDTO> getEmployeeDashboard() {
        AuthResponse.UserData currentUser = authService.getCurrentUser();
        return ResponseEntity.ok(analyticsService.getEmployeeData(currentUser.getId()));
    }

    @GetMapping("/reports/{reportId}/{format}")
    @PreAuthorize("hasAnyRole('COLLECTOR', 'ORGANIZER')")
    @Operation(summary = "Download Analytics Report", description = "Generate and download a specific dashboard report in PDF or Excel format")
    public ResponseEntity<byte[]> downloadReport(@PathVariable String reportId, @PathVariable String format) {
        byte[] content = analyticsService.getReport(reportId, format);
        String contentType = format.equalsIgnoreCase("pdf") ? "application/pdf" : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        String extension = format.equalsIgnoreCase("pdf") ? ".pdf" : ".xlsx";
        
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + reportId + extension)
                .contentType(MediaType.parseMediaType(contentType))
                .body(content);
    }
}
