package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.dto.ApiResponse;
import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.dto.UserLogDTO;
import com.meetingtaskpanner_backend.service.UserLogService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user-logs")
public class UserLogController {

    private final UserLogService userLogService;

    public UserLogController(UserLogService userLogService) {
        this.userLogService = userLogService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ORGANIZER', 'COLLECTOR')")
    public ResponseEntity<ApiResponse<PagedResponseDTO<UserLogDTO>>> getAllLogs(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "User logs fetched successfully",
                userLogService.getAllLogs(search, page, size)
        ));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'COLLECTOR')")
    public ResponseEntity<ApiResponse<PagedResponseDTO<UserLogDTO>>> getLogsByUser(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "User logs fetched successfully",
                userLogService.getLogsByUser(userId, page, size)
        ));
    }

    @GetMapping("/action/{action}")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'COLLECTOR')")
    public ResponseEntity<ApiResponse<PagedResponseDTO<UserLogDTO>>> getLogsByAction(
            @PathVariable String action,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "User logs fetched successfully",
                userLogService.getLogsByAction(action, page, size)
        ));
    }
}
