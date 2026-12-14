
package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.dto.ApiResponse;
import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.dto.TaskDTO;
import com.meetingtaskpanner_backend.service.TaskService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
@Tag(
    name = "Task Management",
    description = "Endpoints for creating, updating, and managing tasks"
)
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // =========================================================
    // MEETING TASKS
    // =========================================================

    @PostMapping("/meeting/{meetingId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create a new meeting task")
    public ResponseEntity<TaskDTO> createTask(
            @PathVariable Long meetingId,
            @RequestBody TaskDTO request) {

        return ResponseEntity.ok(
                taskService.createTask(meetingId, request));
    }

    @GetMapping("/meeting/{meetingId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get tasks by meeting")
    public ResponseEntity<ApiResponse<PagedResponseDTO<TaskDTO>>> getTasksByMeeting(
            @PathVariable Long meetingId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Meeting tasks fetched successfully",
                        taskService.getTasksByMeeting(meetingId, page, size)));
    }

    // =========================================================
    // PROJECT TASKS
    // =========================================================

    @PostMapping("/project/{projectId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create a project task")
    public ResponseEntity<TaskDTO> createProjectTask(
            @PathVariable Long projectId,
            @RequestBody TaskDTO request,
            @RequestHeader("X-XSRF-TOKEN") String csrfToken) {

        return ResponseEntity.ok(
                taskService.createProjectTask(projectId, request));
    }
    @GetMapping("/project/{projectId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get project tasks")
    public ResponseEntity<ApiResponse<List<TaskDTO>>> getTasksByProject(
            @PathVariable Long projectId) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Project tasks fetched successfully",
                        taskService.getTasksByProject(projectId)));
    }

    @PutMapping("/{taskId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update a project task")
    public ResponseEntity<TaskDTO> updateProjectTask(
            @PathVariable Long taskId,
            @RequestBody TaskDTO request) {
        return ResponseEntity.ok(taskService.updateProjectTask(taskId, request));
    }

    @GetMapping("/project/{projectId}/paged")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get paginated project tasks")
    public ResponseEntity<ApiResponse<PagedResponseDTO<TaskDTO>>> getTasksByProjectPaged(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Project tasks fetched successfully",
                        taskService.getTasksByProject(projectId, page, size)));
    }

    // =========================================================
    // ALL TASKS
    // =========================================================

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get all tasks")
    public ResponseEntity<ApiResponse<PagedResponseDTO<TaskDTO>>> getAllTasks(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) List<String> status,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Boolean overdue,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Tasks fetched successfully",
                        taskService.getAllTasks(
                                search, status, department, overdue, page, size)));
    }

    // =========================================================
    // TASKS BY USER
    // =========================================================

    @GetMapping("/user/{userId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get tasks by user")
    public ResponseEntity<ApiResponse<PagedResponseDTO<TaskDTO>>> getTasksByUser(
            @PathVariable Long userId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) List<String> status,
            @RequestParam(required = false) Boolean overdue,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "User tasks fetched successfully",
                        taskService.getTasksByUser(
                                userId, search, status, overdue, page, size)));
    }

    // =========================================================
    // TASK BY ID
    // =========================================================

    @GetMapping("/{taskId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get task by ID")
    public ResponseEntity<TaskDTO> getTaskById(
            @PathVariable Long taskId) {

        return ResponseEntity.ok(taskService.getTaskById(taskId));
    }

    // =========================================================
    // UPDATE TASK STATUS
    // =========================================================

    @PatchMapping("/{taskId}/status")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update task status")
    public ResponseEntity<TaskDTO> updateTaskStatus(
            @PathVariable Long taskId,
            @RequestParam String status) {

        return ResponseEntity.ok(
                taskService.updateTaskStatus(taskId, status));
    }

    // =========================================================
    // UPDATE TASK PROGRESS
    // =========================================================

    @PatchMapping("/{taskId}/progress")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update task progress")
    public ResponseEntity<TaskDTO> updateTaskProgress(
            @PathVariable Long taskId,
            @RequestBody TaskDTO request,
            @RequestHeader("X-XSRF-TOKEN") String csrfToken) {

        return ResponseEntity.ok(
                taskService.updateTaskProgress(taskId, request));
    }

    // =========================================================
    // INCOMPLETE TASKS BY DEPARTMENT
    // =========================================================

    @GetMapping("/incomplete/{department}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get incomplete tasks by department")
    public ResponseEntity<ApiResponse<PagedResponseDTO<TaskDTO>>> getIncompleteTasksByDepartment(
            @PathVariable String department,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Incomplete tasks fetched successfully",
                        taskService.getIncompleteTasksByDepartment(
                                department, page, size)));
    }

    // =========================================================
    // HANDOVER TASK
    // =========================================================

    @PostMapping("/{taskId}/handover")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Handover task")
    public ResponseEntity<TaskDTO> handoverTask(
            @PathVariable Long taskId,
            @RequestParam Long newUserId) {

        return ResponseEntity.ok(
                taskService.handoverTask(taskId, newUserId));
    }

    // =========================================================
    // CARRY FORWARD MEETING TASKS
    // =========================================================

    @PostMapping("/meeting/{meetingId}/carry-forward")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Carry forward tasks")
    public ResponseEntity<List<TaskDTO>> carryForwardTasks(
            @PathVariable Long meetingId,
            @RequestBody Map<String, List<Long>> request) {

        return ResponseEntity.ok(
                taskService.carryForwardTasks(
                        meetingId,
                        request.get("taskIds")));
    }

    // =========================================================
    // DELETE TASK
    // =========================================================

    @DeleteMapping("/{taskId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Delete task")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long taskId) {

        taskService.deleteTask(taskId);

        return ResponseEntity.noContent().build();
    }
}
