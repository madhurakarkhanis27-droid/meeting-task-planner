package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.dto.AttendanceDTO;
import com.meetingtaskpanner_backend.service.AttendanceService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@Tag(name = "Attendance Management", description = "Endpoints for managing meeting attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/meeting/{meetingId}")
    @PreAuthorize("hasRole('ORGANIZER')")
    @Operation(summary = "Update meeting attendance", description = "Bulk update attendance status for all attendees in a specific meeting")
    public ResponseEntity<List<AttendanceDTO>> updateAttendance(
            @PathVariable Long meetingId, 
            @RequestBody List<AttendanceDTO> records) {
        return ResponseEntity.ok(attendanceService.updateAttendance(meetingId, records));
    }

    @GetMapping("/meeting/{meetingId}")
    @Operation(summary = "Get attendance by meeting", description = "Fetch the attendance list for a specific meeting")
    public ResponseEntity<List<AttendanceDTO>> getAttendanceByMeeting(@PathVariable Long meetingId) {
        return ResponseEntity.ok(attendanceService.getAttendanceByMeeting(meetingId));
    }
}
