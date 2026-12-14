
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.dto.TaskDTO;
import com.meetingtaskpanner_backend.dto.UserSummaryDTO;
import com.meetingtaskpanner_backend.entity.*;
import com.meetingtaskpanner_backend.repository.*;
import com.meetingtaskpanner_backend.util.PageMapper;
import com.meetingtaskpanner_backend.util.PaginationUtils;
import com.meetingtaskpanner_backend.util.SecurityUtils;
import com.meetingtaskpanner_backend.exception.MeetingValidationException;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final MeetingRepository meetingRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final TaskAssignedUserRepository taskAssignedUserRepository;
    private final MeetingNoteRepository meetingNoteRepository;
    private final UserLogService userLogService;
    private final SecurityUtils securityUtils;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectTeamRepository projectTeamRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;

    public TaskService(
            TaskRepository taskRepository,
            MeetingRepository meetingRepository,
            UserRepository userRepository,
            EmployeeRepository employeeRepository,
            TaskAssignedUserRepository taskAssignedUserRepository,
            MeetingNoteRepository meetingNoteRepository,
            UserLogService userLogService,
            SecurityUtils securityUtils,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            ProjectTeamRepository projectTeamRepository,
            TeamRepository teamRepository,
            TeamMemberRepository teamMemberRepository) {

        this.taskRepository = taskRepository;
        this.meetingRepository = meetingRepository;
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.taskAssignedUserRepository = taskAssignedUserRepository;
        this.meetingNoteRepository = meetingNoteRepository;
        this.userLogService = userLogService;
        this.securityUtils = securityUtils;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.projectTeamRepository = projectTeamRepository;
        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
    }

    // =========================================================
    // MEETING TASK CREATION
    // =========================================================

    @Transactional
    public TaskDTO createTask(Long meetingId, TaskDTO request) {

        if (request == null) {
            throw new IllegalArgumentException("Task details are required");
        }

        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Meeting not found with id: " + meetingId));

        Long currentUserId = securityUtils.getCurrentUserId();

        boolean isMeetingOwner = Objects.equals(meeting.getUserId(), currentUserId);

        boolean authorized = securityUtils.isAdmin()
                || securityUtils.isCollector()
                || (securityUtils.isOrganizer() && isMeetingOwner);

        if (!authorized) {
            throw new AccessDeniedException("Not authorized to create tasks for this meeting");
        }

        if (meeting.getStatus() != MeetingStatus.ONGOING) {
            throw new MeetingValidationException(
                    "Tasks can be assigned only after the meeting has started.");
        }

        validateTaskTitle(request);

        Task task = new Task();
        task.setTitle(request.getTitle().trim());
        task.setDescription(request.getDescription());
        task.setPriority(parsePriority(request.getPriority()));
        task.setDeadline(request.getDeadline());
        task.setDepartment(meeting.getDepartmentName());
        task.setStatus(TaskStatus.PENDING);
        task.setProgress(0);
        task.setMeetingId(meetingId);
        task.setProjectId(null);
        task.setNoteId(request.getNoteId());

        List<Long> userIds = getRequestedUserIds(request);

        for (Long userId : userIds) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() ->
                            new IllegalArgumentException("User not found or inactive: " + userId));

            Employee employee = employeeRepository.findByUserId(userId)
                    .orElseThrow(() ->
                            new IllegalArgumentException("User is not a registered employee: " + userId));

            if (meeting.getDepartmentName() == null
                    || employee.getDepartmentName() == null
                    || !meeting.getDepartmentName().equalsIgnoreCase(employee.getDepartmentName())) {
                throw new IllegalArgumentException(
                        "Employee " + user.getName() + " does not belong to the meeting department");
            }
        }

        Task savedTask = taskRepository.save(task);

        saveAssignments(savedTask.getId(), userIds);

        logTaskAction("CREATE_TASK", savedTask);

        return mapToDTO(savedTask);
    }

    // =========================================================
    // PROJECT TASK CREATION
    // =========================================================

    @Transactional
    public TaskDTO createProjectTask(Long projectId, TaskDTO request) {

        validateTaskTitle(request);

        Project project = getProject(projectId);

        Long currentUserId = securityUtils.getCurrentUserId();
        validateProjectTaskManagementAccess(project, currentUserId);

        Task task = new Task();
        task.setTitle(request.getTitle().trim());
        task.setDescription(request.getDescription());
        task.setPriority(parsePriority(request.getPriority()));
        task.setDeadline(request.getDeadline());
        task.setMeetingId(null);
        task.setProjectId(projectId);
        task.setNoteId(null);
        Employee projectManagerEmployee = employeeRepository.findByUserId(project.getManagerId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Employee profile not found for project manager: " + project.getManagerId()));

        task.setDepartment(projectManagerEmployee.getDepartmentName());
        task.setStatus(TaskStatus.PENDING);
        task.setProgress(0);

        List<Long> userIds = getRequestedUserIds(request);

        for (Long userId : userIds) {
            userRepository.findById(userId)
                    .orElseThrow(() ->
                            new IllegalArgumentException("User not found or inactive: " + userId));

            if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, userId)) {
                throw new IllegalArgumentException(
                        "User " + userId + " is not a member of project " + projectId);
            }
            if (securityUtils.isTeamLead()
                    && !isUserInLedProjectTeam(projectId, userId, currentUserId)) {
                throw new AccessDeniedException(
                        "Team leads may assign tasks only to members of their teams");
            }
        }

        Task savedTask = taskRepository.save(task);
        saveAssignments(savedTask.getId(), userIds);

        logTaskAction("CREATE_PROJECT_TASK", savedTask);

        return mapToDTO(savedTask);
    }

    @Transactional
    public TaskDTO updateProjectTask(Long taskId, TaskDTO request) {
        validateTaskTitle(request);
        Task task = getTask(taskId);
        if (task.getProjectId() == null) {
            throw new IllegalArgumentException("This task is not part of a project");
        }
        Project project = getProject(task.getProjectId());
        validateProjectTaskManagementAccess(project, requireCurrentUser());

        task.setTitle(request.getTitle().trim());
        task.setDescription(request.getDescription());
        if (request.getPriority() != null && !request.getPriority().isBlank()) {
            task.setPriority(parsePriority(request.getPriority()));
        }
        if (request.getDeadline() != null) {
            task.setDeadline(request.getDeadline());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            task.setStatus(parseSingleStatus(request.getStatus()));
        }
        if (request.getProgress() != null) {
            if (request.getProgress() < 0 || request.getProgress() > 100) {
                throw new IllegalArgumentException("Progress must be between 0 and 100");
            }
            task.setProgress(request.getProgress());
        }

        List<Long> userIds = getRequestedUserIds(request);
        for (Long userId : userIds) {
            userRepository.findById(userId).orElseThrow(() ->
                    new IllegalArgumentException("User not found or inactive: " + userId));
            if (!projectMemberRepository.existsByProjectIdAndUserId(task.getProjectId(), userId)) {
                throw new IllegalArgumentException("User " + userId + " is not a member of this project");
            }
            if (securityUtils.isTeamLead() && !isUserInLedProjectTeam(task.getProjectId(), userId, requireCurrentUser())) {
                throw new AccessDeniedException("Team leads may assign tasks only to members of their teams");
            }
        }

        taskAssignedUserRepository.deleteByTaskId(taskId);
        Task saved = taskRepository.save(task);
        saveAssignments(saved.getId(), userIds);
        logTaskAction("UPDATE_PROJECT_TASK", saved);
        return mapToDTO(saved, true);
    }

    // =========================================================
    // COMMON VALIDATION AND ASSIGNMENT HELPERS
    // =========================================================

    private void validateTaskTitle(TaskDTO request) {
        if (request == null || request.getTitle() == null
                || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Task title is required");
        }
    }

    private TaskPriority parsePriority(String priority) {
        if (priority == null || priority.isBlank()) {
            return TaskPriority.MEDIUM;
        }

        return TaskPriority.valueOf(
                priority.trim().toUpperCase().replace(" ", "_"));
    }

    private void saveAssignments(Long taskId, List<Long> userIds) {
        for (Long userId : userIds) {
            TaskAssignedUser assignment = new TaskAssignedUser();
            assignment.setTaskId(taskId);
            assignment.setUserId(userId);
            assignment.setStatus(TaskStatus.PENDING);
            assignment.setProgress(0);
            taskAssignedUserRepository.save(assignment);
        }
    }

    private List<Long> getRequestedUserIds(TaskDTO request) {

        List<Long> userIds = new ArrayList<>();

        if (request.getAssignedUserIds() != null
                && !request.getAssignedUserIds().isEmpty()) {
            userIds.addAll(request.getAssignedUserIds());
        } else if (request.getAssignedUsers() != null
                && !request.getAssignedUsers().isEmpty()) {
            userIds.addAll(request.getAssignedUsers().stream()
                    .map(UserSummaryDTO::getId)
                    .collect(Collectors.toList()));
        }

        return userIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Project not found with id: " + projectId));
    }

    private Meeting getMeeting(Long meetingId) {
        return meetingRepository.findById(meetingId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Meeting not found with id: " + meetingId));
    }

    // =========================================================
    // PROJECT TASK RETRIEVAL
    // =========================================================

    public List<TaskDTO> getTasksByProject(Long projectId) {

        Project project = getProject(projectId);
        validateProjectViewAccess(project);

        return taskRepository.findByProjectId(projectId).stream()
                .map(task -> mapToDTO(task, true))
                .collect(Collectors.toList());
    }

    public PagedResponseDTO<TaskDTO> getTasksByProject(
            Long projectId, int page, int size) {

        Project project = getProject(projectId);
        validateProjectViewAccess(project);

        Pageable pageable = PaginationUtils.createPageable(
                page, size, "updatedAt", Sort.Direction.DESC);

        return PageMapper.toPagedResponse(
                taskRepository.findByProjectId(projectId, pageable)
                        .map(task -> mapToDTO(task, true)));
    }

    // =========================================================
    // MEETING TASK RETRIEVAL
    // =========================================================

    public List<TaskDTO> getTasksByMeeting(Long meetingId) {

        Meeting meeting = getMeeting(meetingId);
        validateMeetingViewAccess(meeting);

        return taskRepository.findByMeetingId(meetingId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public PagedResponseDTO<TaskDTO> getTasksByMeeting(
            Long meetingId, int page, int size) {

        Meeting meeting = getMeeting(meetingId);
        validateMeetingViewAccess(meeting);

        Pageable pageable = PaginationUtils.createPageable(
                page, size, "updatedAt", Sort.Direction.DESC);

        return PageMapper.toPagedResponse(
                taskRepository.findByMeetingId(meetingId, pageable)
                        .map(this::mapToDTO));
    }

    // =========================================================
    // TASKS BY USER
    // =========================================================

    public PagedResponseDTO<TaskDTO> getTasksByUser(
            Long userId,
            String search,
            List<String> status,
            Boolean overdue,
            int page,
            int size) {

        requireCurrentUser();

        Pageable pageable = PaginationUtils.createPageable(
                page, size, "updatedAt", Sort.Direction.DESC);

        String normalizedSearch =
                search != null && !search.isBlank() ? search.trim() : null;

        List<TaskStatus> statuses = parseStatuses(status);

        if (Boolean.TRUE.equals(overdue)) {
            List<TaskStatus> inactive = Arrays.asList(
                    TaskStatus.COMPLETED, TaskStatus.CLOSED);

            return PageMapper.toPagedResponse(
                    taskRepository.findOverdueByUserIdWithFilters(
                            userId, normalizedSearch, inactive, LocalDate.now(), pageable)
                            .map(this::mapToDTO));
        }

        if (statuses == null || statuses.isEmpty()) {
            return PageMapper.toPagedResponse(
                    taskRepository.findByUserIdWithoutStatusFilters(
                            userId, normalizedSearch, pageable)
                            .map(this::mapToDTO));
        }

        return PageMapper.toPagedResponse(
                taskRepository.findByUserIdWithStatusFilters(
                        userId, normalizedSearch, statuses, pageable)
                        .map(this::mapToDTO));
    }

    // =========================================================
    // UPDATE TASK STATUS
    // =========================================================

    @Transactional
    public TaskDTO updateTaskStatus(Long taskId, String status) {

        Long currentUserId = requireCurrentUser();

        Task task = getTask(taskId);
        validateEmployeeProjectMembership(task, currentUserId);
        TaskAssignedUser assignment = getUserAssignment(taskId, currentUserId);

        TaskStatus newStatus = parseSingleStatus(status);

        assignment.setStatus(newStatus);

        if (newStatus == TaskStatus.COMPLETED) {
            assignment.setProgress(100);
        } else if (newStatus == TaskStatus.PENDING) {
            assignment.setProgress(0);
        }

        taskAssignedUserRepository.save(assignment);

        updateAggregateTaskStatus(taskId);

        Task updatedTask = getTask(taskId);

        logTaskAction("UPDATE_TASK_STATUS", updatedTask,
                "User specific status update to " + newStatus);

        return mapToDTO(updatedTask);
    }

    // =========================================================
    // UPDATE TASK PROGRESS
    // =========================================================

    @Transactional
    public TaskDTO updateTaskProgress(Long taskId, TaskDTO request) {

        if (request == null) {
            throw new IllegalArgumentException("Progress details are required");
        }

        Long currentUserId = requireCurrentUser();

        Task task = getTask(taskId);
        validateEmployeeProjectMembership(task, currentUserId);
        TaskAssignedUser assignment = getUserAssignment(taskId, currentUserId);

        if (request.getProgress() != null) {
            int progress = request.getProgress();

            if (progress < 0 || progress > 100) {
                throw new IllegalArgumentException("Progress must be between 0 and 100");
            }

            assignment.setProgress(progress);

            if (progress == 100) {
                assignment.setStatus(TaskStatus.COMPLETED);
            } else if (progress > 0) {
                assignment.setStatus(TaskStatus.IN_PROGRESS);
            } else {
                assignment.setStatus(TaskStatus.PENDING);
            }
        }

        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            TaskStatus status = parseSingleStatus(request.getStatus());
            assignment.setStatus(status);

            if (status == TaskStatus.COMPLETED) {
                assignment.setProgress(100);
            } else if (status == TaskStatus.PENDING) {
                assignment.setProgress(0);
            }
        }

        if (request.getProgressNotes() != null) {
            assignment.setProgressNotes(request.getProgressNotes());
        }

        taskAssignedUserRepository.save(assignment);
        updateAggregateTaskStatus(taskId);

        Task updatedTask = getTask(taskId);

        logTaskAction("UPDATE_TASK_PROGRESS", updatedTask,
                "User specific progress update");

        return mapToDTO(updatedTask);
    }

    // =========================================================
    // AGGREGATE TASK STATUS
    // =========================================================

    private void updateAggregateTaskStatus(Long taskId) {

        Task task = getTask(taskId);

        List<TaskAssignedUser> assignments =
                taskAssignedUserRepository.findByTaskId(taskId);

        if (assignments.isEmpty()) {
            return;
        }

        int total = assignments.size();

        long completed = assignments.stream()
                .filter(a -> a.getStatus() == TaskStatus.COMPLETED)
                .count();

        long pending = assignments.stream()
                .filter(a -> a.getStatus() == TaskStatus.PENDING)
                .count();

        if (completed == total) {
            task.setStatus(TaskStatus.COMPLETED);
            task.setProgress(100);
        } else if (pending == total) {
            task.setStatus(TaskStatus.PENDING);
            task.setProgress(0);
        } else {
            task.setStatus(TaskStatus.IN_PROGRESS);

            int completionRatio = (int) ((completed * 100) / total);

            if (completionRatio == 0) {
                double average = assignments.stream()
                        .mapToInt(TaskAssignedUser::getProgress)
                        .average()
                        .orElse(0);

                task.setProgress(Math.max(0, (int) average));
            } else {
                task.setProgress(completionRatio);
            }
        }

        taskRepository.save(task);
    }

    // =========================================================
    // HANDOVER TASK
    // =========================================================

    @Transactional
    public TaskDTO handoverTask(Long taskId, Long newUserId) {

        if (newUserId == null) {
            throw new IllegalArgumentException("New assignee is required");
        }

        Task task = getTask(taskId);
        Long currentUserId = requireCurrentUser();

        if (task.getMeetingId() != null) {
            Meeting meeting = getMeeting(task.getMeetingId());
            validateMeetingManagementAccess(meeting);
        } else if (task.getProjectId() != null) {
            Project project = getProject(task.getProjectId());
            validateProjectTaskManagementAccess(project, currentUserId);

            if (!projectMemberRepository.existsByProjectIdAndUserId(
                    project.getId(), newUserId)) {
                throw new IllegalArgumentException(
                        "Target user is not a member of this project");
            }
            if (securityUtils.isTeamLead()
                    && !isUserInLedProjectTeam(project.getId(), newUserId, currentUserId)) {
                throw new AccessDeniedException(
                        "Team leads may assign tasks only to members of their teams");
            }
        } else {
            throw new IllegalArgumentException(
                    "Task is not associated with a meeting or project");
        }

        User newUser = userRepository.findById(newUserId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Target user not found or inactive"));

        Employee newEmployee = employeeRepository.findByUserId(newUserId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Target user is not a registered employee"));

        if (task.getMeetingId() != null) {
            String department = task.getDepartment();
            String employeeDepartment = newEmployee.getDepartmentName();

            if (department == null || employeeDepartment == null
                    || !department.equalsIgnoreCase(employeeDepartment)) {
                throw new IllegalArgumentException(
                        "Cannot handover task to an employee from a different department");
            }
        }

        List<TaskAssignedUser> currentAssignments =
                taskAssignedUserRepository.findByTaskId(taskId);

        String oldAssignees = currentAssignments.stream()
                .map(a -> userRepository.findById(a.getUserId())
                        .map(User::getName).orElse("Unknown"))
                .collect(Collectors.joining(", "));

        taskAssignedUserRepository.deleteByTaskId(taskId);

        TaskAssignedUser newAssignment = new TaskAssignedUser();
        newAssignment.setTaskId(taskId);
        newAssignment.setUserId(newUserId);
        newAssignment.setStatus(TaskStatus.PENDING);
        newAssignment.setProgress(0);

        taskAssignedUserRepository.save(newAssignment);

        task.setStatus(TaskStatus.PENDING);
        task.setProgress(0);
        task.setProgressNotes(null);

        Task savedTask = taskRepository.save(task);

        logTaskAction("HANDOVER_TASK", savedTask,
                String.format("Handed over from [%s] to [%s]",
                        oldAssignees, newUser.getName()));

        return mapToDTO(savedTask);
    }

    // =========================================================
    // INCOMPLETE TASKS BY DEPARTMENT
    // =========================================================

    public List<TaskDTO> getIncompleteTasksByDepartment(String department) {
        requireCurrentUser();

        List<Meeting> meetings = meetingRepository.findAll().stream()
                .filter(m -> m.getDepartmentName() != null
                        && m.getDepartmentName().equalsIgnoreCase(department))
                .collect(Collectors.toList());

        List<Long> meetingIds = meetings.stream()
                .map(Meeting::getId)
                .collect(Collectors.toList());

        if (meetingIds.isEmpty()) {
            return new ArrayList<>();
        }

        return taskRepository.findByMeetingIdIn(meetingIds).stream()
                .filter(t -> t.getStatus() != TaskStatus.COMPLETED
                        && t.getStatus() != TaskStatus.CLOSED)
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public PagedResponseDTO<TaskDTO> getIncompleteTasksByDepartment(
            String department, int page, int size) {
        requireCurrentUser();

        Pageable pageable = PaginationUtils.createPageable(
                page, size, "deadline", Sort.Direction.ASC);

        return PageMapper.toPagedResponse(
                taskRepository.findIncompleteByDepartment(
                        department,
                        List.of(TaskStatus.COMPLETED, TaskStatus.CLOSED),
                        pageable)
                        .map(this::mapToDTO));
    }

    // =========================================================
    // CARRY FORWARD MEETING TASKS
    // =========================================================

    @Transactional
    public List<TaskDTO> carryForwardTasks(Long meetingId, List<Long> taskIds) {

        if (taskIds == null || taskIds.isEmpty()) {
            return new ArrayList<>();
        }

        Meeting meeting = getMeeting(meetingId);
        validateMeetingManagementAccess(meeting);

        List<Long> uniqueIds = taskIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (uniqueIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<Task> oldTasks = taskRepository.findAllById(uniqueIds);

        if (oldTasks.size() != uniqueIds.size()) {
            throw new IllegalArgumentException(
                    "One or more selected tasks do not exist");
        }

        for (Task oldTask : oldTasks) {
            if (!Objects.equals(oldTask.getMeetingId(), meetingId)) {
                throw new IllegalArgumentException(
                        "Every selected task must belong to the specified meeting");
            }

            if (oldTask.getStatus() == TaskStatus.COMPLETED
                    || oldTask.getStatus() == TaskStatus.CLOSED) {
                throw new IllegalArgumentException(
                        "Completed or closed tasks cannot be carried forward");
            }
        }

        List<TaskDTO> results = new ArrayList<>();

        for (Task oldTask : oldTasks) {

            Task newTask = new Task();
            newTask.setTitle(oldTask.getTitle());
            newTask.setDescription(oldTask.getDescription());
            newTask.setPriority(oldTask.getPriority());
            newTask.setDeadline(oldTask.getDeadline());
            newTask.setDepartment(oldTask.getDepartment());
            newTask.setStatus(TaskStatus.PENDING);
            newTask.setProgress(0);
            newTask.setMeetingId(meetingId);
            newTask.setProjectId(null);

            Task savedNewTask = taskRepository.save(newTask);

            List<TaskAssignedUser> oldAssignments =
                    taskAssignedUserRepository.findByTaskId(oldTask.getId());

            for (TaskAssignedUser oldAssignment : oldAssignments) {
                TaskAssignedUser newAssignment = new TaskAssignedUser();
                newAssignment.setTaskId(savedNewTask.getId());
                newAssignment.setUserId(oldAssignment.getUserId());
                newAssignment.setStatus(TaskStatus.PENDING);
                newAssignment.setProgress(0);
                taskAssignedUserRepository.save(newAssignment);
            }

            oldTask.setStatus(TaskStatus.CLOSED);
            taskRepository.save(oldTask);

            logTaskAction("CARRY_FORWARD_TASK_SOURCE", oldTask);
            logTaskAction("CARRY_FORWARD_TASK_DEST", savedNewTask);

            results.add(mapToDTO(savedNewTask));
        }

        return results;
    }

    // =========================================================
    // GET TASK BY ID
    // =========================================================

    public TaskDTO getTaskById(Long taskId) {

        Task task = getTask(taskId);
        validateTaskViewAccess(task);

        return mapToDTO(task);
    }

    // =========================================================
    // GET ALL TASKS
    // =========================================================

    public PagedResponseDTO<TaskDTO> getAllTasks(
            String search,
            List<String> status,
            String department,
            Boolean overdue,
            int page,
            int size) {

        requireCurrentUser();

        Pageable pageable = PaginationUtils.createPageable(
                page, size, "updatedAt", Sort.Direction.DESC);

        String normalizedSearch =
                search != null && !search.isBlank() ? search.trim() : null;

        String normalizedDepartment =
                department != null && !department.isBlank()
                        && !department.equalsIgnoreCase("ALL")
                        ? department.trim() : null;

        List<TaskStatus> statuses = parseStatuses(status);

        if (Boolean.TRUE.equals(overdue)) {
            List<TaskStatus> inactive = Arrays.asList(
                    TaskStatus.COMPLETED, TaskStatus.CLOSED);

            return PageMapper.toPagedResponse(
                    taskRepository.findOverdueWithFilters(
                            normalizedSearch, inactive, LocalDate.now(),
                            normalizedDepartment, pageable)
                            .map(this::mapToDTO));
        }

        if (statuses == null || statuses.isEmpty()) {
            return PageMapper.toPagedResponse(
                    taskRepository.findAllWithoutStatusFilters(
                            normalizedSearch, normalizedDepartment, pageable)
                            .map(this::mapToDTO));
        }

        return PageMapper.toPagedResponse(
                taskRepository.findAllWithStatusFilters(
                        normalizedSearch, statuses,
                        normalizedDepartment, pageable)
                        .map(this::mapToDTO));
    }

    // =========================================================
    // DELETE TASK
    // =========================================================

    @Transactional
    public void deleteTask(Long taskId) {

        Task task = getTask(taskId);
        Long currentUserId = requireCurrentUser();

        if (task.getMeetingId() != null) {
            Meeting meeting = getMeeting(task.getMeetingId());
            validateMeetingManagementAccess(meeting);
        } else if (task.getProjectId() != null) {
            Project project = getProject(task.getProjectId());
            validateProjectTaskManagementAccess(project, currentUserId);
        } else {
            throw new IllegalArgumentException(
                    "Task is not associated with a meeting or project");
        }

        taskAssignedUserRepository.deleteByTaskId(taskId);
        taskRepository.deleteById(taskId);
    }

    // =========================================================
    // AUTHORIZATION HELPERS
    // =========================================================

    private Long requireCurrentUser() {
        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null) {
            throw new AccessDeniedException("No authenticated user found");
        }

        return currentUserId;
    }

    private void validateEmployeeProjectMembership(Task task, Long userId) {
        if (securityUtils.isEmployee()
                && task.getProjectId() != null
                && !projectMemberRepository.existsByProjectIdAndUserId(
                        task.getProjectId(), userId)) {
            throw new AccessDeniedException(
                    "Project membership is required to update this project task");
        }
    }

    private void validateProjectTaskManagementAccess(Project project, Long currentUserId) {
        boolean privileged = securityUtils.isAdmin()
                || securityUtils.isOrganizer()
                || securityUtils.isCollector();
        boolean owningManager = securityUtils.isProjectManager()
                && Objects.equals(project.getManagerId(), currentUserId);
        boolean authorizedTeamLead = securityUtils.isTeamLead()
                && projectTeamRepository.findByProjectId(project.getId()).stream()
                        .map(ProjectTeam::getTeamId)
                        .map(teamRepository::findById)
                        .flatMap(java.util.Optional::stream)
                        .anyMatch(team -> Objects.equals(team.getTeamLeadUserId(), currentUserId));

        if (!privileged && !owningManager && !authorizedTeamLead) {
            throw new AccessDeniedException(
                    "Only this project's manager or an assigned team lead may manage its tasks");
        }
    }

    private boolean isUserInLedProjectTeam(Long projectId, Long assigneeId, Long leadId) {
        return projectTeamRepository.findByProjectId(projectId).stream()
                .map(ProjectTeam::getTeamId)
                .map(teamRepository::findById)
                .flatMap(java.util.Optional::stream)
                .filter(team -> Objects.equals(team.getTeamLeadUserId(), leadId))
                .anyMatch(team -> teamMemberRepository.existsByTeamIdAndUserId(team.getId(), assigneeId));
    }

    private void validateProjectViewAccess(Project project) {
        requireCurrentUser();
    }

    private void validateMeetingManagementAccess(Meeting meeting) {

        Long currentUserId = requireCurrentUser();

        boolean isOwner = Objects.equals(meeting.getUserId(), currentUserId);

        if (!securityUtils.isAdmin()
                && !securityUtils.isCollector()
                && !(securityUtils.isOrganizer() && isOwner)) {
            throw new AccessDeniedException(
                    "You are not authorized to manage tasks for this meeting");
        }
    }

    private void validateMeetingViewAccess(Meeting meeting) {

        Long currentUserId = requireCurrentUser();

        if (securityUtils.isAdmin()
                || securityUtils.isCollector()
                || (securityUtils.isOrganizer()
                    && Objects.equals(meeting.getUserId(), currentUserId))) {
            return;
        }

        boolean assigned = taskRepository.findByMeetingId(meeting.getId())
                .stream()
                .anyMatch(task ->
                        taskAssignedUserRepository
                                .findByTaskIdAndUserId(task.getId(), currentUserId)
                                .isPresent());

        if (!assigned) {
            throw new AccessDeniedException(
                    "You are not authorized to view these meeting tasks");
        }
    }

    private void validateTaskViewAccess(Task task) {

        if (task.getProjectId() != null) {
            validateProjectViewAccess(getProject(task.getProjectId()));
        } else if (task.getMeetingId() != null) {
            validateMeetingViewAccess(getMeeting(task.getMeetingId()));
        } else {
            throw new AccessDeniedException("Not authorized to view this task");
        }
    }

    private Task getTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Task not found with id: " + taskId));
    }

    private TaskAssignedUser getUserAssignment(Long taskId, Long userId) {
        return taskAssignedUserRepository.findByTaskIdAndUserId(taskId, userId)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "You are not assigned to this task"));
    }

    private TaskStatus parseSingleStatus(String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Task status is required");
        }

        return TaskStatus.valueOf(
                status.trim().toUpperCase().replace(" ", "_"));
    }

    private List<TaskStatus> parseStatuses(List<String> status) {

        if (status == null || status.isEmpty()) {
            return null;
        }

        List<TaskStatus> statuses = status.stream()
                .filter(s -> s != null && !s.isBlank()
                        && !s.equalsIgnoreCase("ALL"))
                .map(this::parseSingleStatus)
                .distinct()
                .collect(Collectors.toList());

        return statuses.isEmpty() ? null : statuses;
    }

    // =========================================================
    // MAP TASK ENTITY TO DTO
    // =========================================================

    private TaskDTO mapToDTO(Task task) {
        return mapToDTO(task, false);
    }

    private TaskDTO mapToDTO(Task task, boolean includeAllAssignees) {

        TaskDTO dto = new TaskDTO();

        dto.setId(task.getId());
        dto.setTitle(task.getTitle());
        dto.setDescription(task.getDescription());
        dto.setPriority(task.getPriority().name());
        dto.setDeadline(task.getDeadline());
        dto.setDepartment(task.getDepartment());
        dto.setStatus(task.getStatus().name());
        dto.setProgress(task.getProgress());
        dto.setProgressNotes(task.getProgressNotes());
        dto.setMeetingId(task.getMeetingId());
        dto.setProjectId(task.getProjectId());
        dto.setNoteId(task.getNoteId());
        dto.setCreatedAt(task.getCreatedAt());
        dto.setUpdatedAt(task.getUpdatedAt());

        if (task.getMeetingId() != null) {
            meetingRepository.findById(task.getMeetingId())
                    .ifPresent(m -> dto.setMeetingTitle(m.getTitle()));
        }

        if (task.getProjectId() != null) {
            projectRepository.findById(task.getProjectId())
                    .ifPresent(p -> dto.setProjectName(p.getName()));
        }

        List<TaskAssignedUser> assignments =
                taskAssignedUserRepository.findByTaskId(task.getId());

        List<Long> userIds = assignments.stream()
                .map(TaskAssignedUser::getUserId)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, User> userMap = userRepository.findAllById(userIds)
                .stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        List<UserSummaryDTO> assignedUsers = assignments.stream()
                .map(a -> {
                    User user = userMap.get(a.getUserId());

                    if (user == null) {
                        return new UserSummaryDTO(
                                a.getUserId(), "Unknown", "");
                    }

                    UserSummaryDTO summary = new UserSummaryDTO(
                            user.getId(), user.getName(), user.getEmail());

                    summary.setStatus(a.getStatus().name());
                    summary.setProgress(a.getProgress());
                    summary.setProgressNotes(a.getProgressNotes());
                    summary.setUpdatedAt(a.getUpdatedAt());

                    return summary;
                })
                .collect(Collectors.toList());

        dto.setAssignedUsers(assignedUsers);

        return dto;
    }

    // =========================================================
    // TASK ACTION LOGGING
    // =========================================================

    private void logTaskAction(String action, Task task) {
        logTaskAction(action, task, null);
    }

    private void logTaskAction(
            String action, Task task, String customDetail) {

        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null) {
            return;
        }

        String detail = String.format(
                "Task ID: %d | Title: %s | Status: %s",
                task.getId(),
                task.getTitle(),
                task.getStatus().name());

        if (customDetail != null && !customDetail.isBlank()) {
            detail += " | " + customDetail;
        }

        userLogService.logAction(currentUserId, action, detail);
    }
}
