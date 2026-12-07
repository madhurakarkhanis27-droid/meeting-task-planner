package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.dto.ApiResponse;
import com.meetingtaskpanner_backend.dto.MeetingRequestDTO;
import com.meetingtaskpanner_backend.dto.MeetingResponseDTO;
import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.dto.UserSummaryDTO;
import com.meetingtaskpanner_backend.service.MeetingService;
import com.meetingtaskpanner_backend.service.ReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.Valid;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api")
@Tag(name = "Meeting Management", description = "Endpoints for creating, updating, and managing meetings")
public class MeetingController {

    private final MeetingService meetingService;
    private final ReportService reportService;

    public MeetingController(MeetingService meetingService, ReportService reportService) {
        this.meetingService = meetingService;
        this.reportService = reportService;
    }

    @PostMapping("/meetings")
    @PreAuthorize("hasRole('ORGANIZER')")
    @Operation(summary = "Create a new meeting", description = "Organizers can create new meetings with attendees and agenda")
    public ResponseEntity<MeetingResponseDTO> createMeeting(@Valid @RequestBody MeetingRequestDTO request) {
        return ResponseEntity.ok(meetingService.createMeeting(request));
    }

    @PutMapping("/meetings/{id}")
    @PreAuthorize("hasRole('ORGANIZER')")
    @Operation(summary = "Update an existing meeting", description = "Update details of a meeting by its ID")
    public ResponseEntity<MeetingResponseDTO> updateMeeting(@PathVariable Long id, @Valid @RequestBody MeetingRequestDTO request) {
        return ResponseEntity.ok(meetingService.updateMeeting(id, request));
    }

    @DeleteMapping("/meetings/{id}")
    @PreAuthorize("hasRole('ORGANIZER')")
    @Operation(summary = "Delete a meeting", description = "Remove a meeting from the system by its ID")
    public ResponseEntity<Void> deleteMeeting(@PathVariable Long id) {
        meetingService.deleteMeeting(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/meetings/{id}/status")
    @PreAuthorize("hasRole('ORGANIZER')")
    @Operation(summary = "Update meeting status", description = "Change the status of a specific meeting")
    public ResponseEntity<MeetingResponseDTO> updateMeetingStatus(@PathVariable Long id, @RequestParam String status) {
        return ResponseEntity.ok(meetingService.updateMeetingStatus(id, status));
    }

    @GetMapping("/meetings/{id}")
    @Operation(summary = "Get meeting by ID", description = "Retrieve full details of a specific meeting")
    public ResponseEntity<MeetingResponseDTO> getMeetingById(@PathVariable Long id) {
        return ResponseEntity.ok(meetingService.getMeetingById(id));
    }

    @GetMapping("/meetings")
    @Operation(summary = "Get all meetings", description = "Fetch a paginated list of meetings with optional filters")
    public ResponseEntity<ApiResponse<PagedResponseDTO<MeetingResponseDTO>>> getAllMeetings(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long attendeeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "Meetings fetched successfully",
                meetingService.getAllMeetings(search, status, department, date, attendeeId, page, size)
        ));
    }

    @GetMapping("/meetings/attendee/{userId}")
    @Operation(summary = "Get meetings by attendee", description = "Fetch meetings where the specific user is an attendee")
    public ResponseEntity<ApiResponse<PagedResponseDTO<MeetingResponseDTO>>> getMeetingsByAttendee(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "Attendee meetings fetched successfully",
                meetingService.getMeetingsByAttendee(userId, page, size)
        ));
    }

    @GetMapping("/meetings/{id}/employees")
    @Operation(summary = "Get meeting employees", description = "Get list of employees associated with a meeting")
    public ResponseEntity<List<UserSummaryDTO>> getMeetingEmployees(@PathVariable Long id) {
        return ResponseEntity.ok(meetingService.getMeetingEmployees(id));
    }

    @GetMapping("/users/list")
    @Operation(summary = "Get user summary list", description = "Fetch a paginated summary list of all users")
    public ResponseEntity<ApiResponse<PagedResponseDTO<UserSummaryDTO>>> getUserList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "Users fetched successfully",
                meetingService.getAllUsersSummary(page, size)
        ));
    }

    @GetMapping("/users/department/{department}")
    @Operation(summary = "Get users by department", description = "Fetch users belonging to a specific department")
    public ResponseEntity<ApiResponse<PagedResponseDTO<UserSummaryDTO>>> getUsersByDepartment(
            @PathVariable String department,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "Users fetched successfully",
                meetingService.getUsersSummaryByDepartment(department, page, size)
        ));
    }

    @GetMapping("/meetings/{id}/report/pdf")
    @Operation(summary = "Download PDF report", description = "Generate and download the Minutes of Meeting (MoM) in PDF format")
    public ResponseEntity<byte[]> downloadPdfReport(@PathVariable Long id) throws IOException {
        byte[] pdf = reportService.generatePdfReport(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=MoM_" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/meetings/{id}/report/pdf/preview")
    @Operation(summary = "Preview PDF report", description = "Generate and preview the Minutes of Meeting (MoM) in PDF format in browser")
    public ResponseEntity<byte[]> previewPdfReport(@PathVariable Long id) throws IOException {
        byte[] pdf = reportService.generatePdfReport(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=MoM_" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/meetings/{id}/report/docx")
    @Operation(summary = "Download DOCX report", description = "Generate and download the Minutes of Meeting (MoM) in DOCX format")
    public ResponseEntity<byte[]> downloadDocxReport(@PathVariable Long id) throws IOException {
        byte[] docx = reportService.generateDocxReport(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=MoM_" + id + ".docx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .body(docx);
    }
}
