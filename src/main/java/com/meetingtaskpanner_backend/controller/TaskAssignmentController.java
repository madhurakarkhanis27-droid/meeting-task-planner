
package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.dto.TaskAssignmentRequestDTO;
import com.meetingtaskpanner_backend.dto.TaskAssignmentRecommendationDTO;
import com.meetingtaskpanner_backend.dto.TaskProgressUpdateDTO;
import com.meetingtaskpanner_backend.entity.TaskAssignedUser;
import com.meetingtaskpanner_backend.service.TaskAssignmentService;
import com.meetingtaskpanner_backend.util.SecurityUtils;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/task-assignments")
public class TaskAssignmentController {

    private final TaskAssignmentService taskAssignmentService;
    private final SecurityUtils securityUtils;

    public TaskAssignmentController(
            TaskAssignmentService taskAssignmentService,
            SecurityUtils securityUtils) {

        this.taskAssignmentService = taskAssignmentService;
        this.securityUtils = securityUtils;
    }

    // Get employee recommendations for a task.
    @PostMapping("/recommend/{taskId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER', 'COLLECTOR', 'PROJECT_MANAGER', 'TEAM_LEAD')")
    public ResponseEntity<List<TaskAssignmentRecommendationDTO>>
    recommendEmployees(
            @PathVariable Long taskId,
            @RequestBody(required = false)
            TaskAssignmentRequestDTO request) {

        List<Long> skillIds = request == null
                ? List.of()
                : request.getRequiredSkillIds();

        return ResponseEntity.ok(
                taskAssignmentService.recommendEmployees(taskId, skillIds));
    }

    // Assign task to selected employee.
    @PostMapping("/assign/{taskId}/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER', 'COLLECTOR', 'PROJECT_MANAGER', 'TEAM_LEAD')")
    public ResponseEntity<TaskAssignedUser> assignTask(
            @PathVariable Long taskId,
            @PathVariable Long userId) {

        TaskAssignedUser assignment =
                taskAssignmentService.assignTask(taskId, userId);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assignment);
    }

    // Get tasks assigned to the currently logged-in employee.
    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<TaskAssignedUser>> getMyAssignments() {

        Long userId = securityUtils.getCurrentUserId();

        return ResponseEntity.ok(
                taskAssignmentService.getEmployeeAssignments(userId));
    }

    // Update progress of the logged-in employee's assignment.
    @PutMapping("/progress/{assignmentId}")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<TaskAssignedUser> updateTaskProgress(
            @PathVariable Long assignmentId,
            @RequestBody TaskProgressUpdateDTO request) {

        Long userId = securityUtils.getCurrentUserId();

        TaskAssignedUser updatedAssignment =
                taskAssignmentService.updateTaskProgress(
                        assignmentId, userId, request);

        return ResponseEntity.ok(updatedAssignment);
    }
}
