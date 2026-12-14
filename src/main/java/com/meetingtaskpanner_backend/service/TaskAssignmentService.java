
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.TaskAssignmentRecommendationDTO;
import com.meetingtaskpanner_backend.dto.TaskProgressUpdateDTO;
import com.meetingtaskpanner_backend.entity.*;
import com.meetingtaskpanner_backend.repository.*;
import com.meetingtaskpanner_backend.util.SecurityUtils;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TaskAssignmentService {

    private final TaskRepository taskRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeSkillRepository employeeSkillRepository;
    private final UserRepository userRepository;
    private final TaskAssignedUserRepository assignmentRepository;
    private final SkillRepository skillRepository;
    private final AvailabilityService availabilityService;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectTeamRepository projectTeamRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final MeetingRepository meetingRepository;
    private final SecurityUtils securityUtils;

    public TaskAssignmentService(
            TaskRepository taskRepository,
            EmployeeRepository employeeRepository,
            EmployeeSkillRepository employeeSkillRepository,
            UserRepository userRepository,
            TaskAssignedUserRepository assignmentRepository,
            SkillRepository skillRepository,
            AvailabilityService availabilityService,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            ProjectTeamRepository projectTeamRepository,
            TeamRepository teamRepository,
            TeamMemberRepository teamMemberRepository,
            MeetingRepository meetingRepository,
            SecurityUtils securityUtils) {

        this.taskRepository = taskRepository;
        this.employeeRepository = employeeRepository;
        this.employeeSkillRepository = employeeSkillRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.skillRepository = skillRepository;
        this.availabilityService = availabilityService;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.projectTeamRepository = projectTeamRepository;
        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.meetingRepository = meetingRepository;
        this.securityUtils = securityUtils;
    }

    // ================= AUTHORIZATION =================

    private void validateAssignmentManagementAccess(Task task) {

        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null) {
            throw new AccessDeniedException("Authentication required");
        }

        // ADMIN, ORGANIZER and COLLECTOR can manage all assignments.
        if (securityUtils.isAdmin()
                || securityUtils.isOrganizer()
                || securityUtils.isCollector()) {
            return;
        }

        // Project-based task authorization.
        if (task.getProjectId() != null) {

            Project project = projectRepository.findById(task.getProjectId())
                    .orElseThrow(() ->
                            new IllegalArgumentException("Project not found"));

            // Only the manager of this project can manage its assignments.
            if (securityUtils.isProjectManager()
                    && Objects.equals(project.getManagerId(), currentUserId)) {
                return;
            }

            // A team lead can manage assignments only in projects
            // linked to a team they lead.
            if (securityUtils.isTeamLead()
                    && !getManagedTeamIdsForProject(
                            task.getProjectId(), currentUserId).isEmpty()) {
                return;
            }

            throw new AccessDeniedException(
                    "You are not authorized to assign tasks in this project");
        }

        // Meeting-based task authorization.
        if (task.getMeetingId() != null) {

            Meeting meeting = meetingRepository.findById(task.getMeetingId())
                    .orElseThrow(() ->
                            new IllegalArgumentException("Meeting not found"));

            if (securityUtils.isOrganizer()
                    && Objects.equals(meeting.getUserId(), currentUserId)) {
                return;
            }
        }

        throw new AccessDeniedException(
                "You are not authorized to assign this task");
    }

    // Find the teams led by this user that are linked to this project.
    private List<Long> getManagedTeamIdsForProject(
            Long projectId, Long teamLeadUserId) {

        List<Team> managedTeams =
                teamRepository.findByTeamLeadUserId(teamLeadUserId);

        List<Long> teamIds = new ArrayList<>();

        for (Team team : managedTeams) {

            if (projectTeamRepository.existsByProjectIdAndTeamId(
                    projectId, team.getId())) {

                teamIds.add(team.getId());
            }
        }

        return teamIds;
    }

    // Check whether an employee belongs to one of the specified teams.
    private boolean isEmployeeInTeams(Long userId, List<Long> teamIds) {

        if (userId == null || teamIds == null || teamIds.isEmpty()) {
            return false;
        }

        for (Long teamId : teamIds) {

            if (teamMemberRepository.existsByTeamIdAndUserId(
                    teamId, userId)) {
                return true;
            }
        }

        return false;
    }

    // ================= EMPLOYEE RECOMMENDATIONS =================

    @Transactional(readOnly = true)
    public List<TaskAssignmentRecommendationDTO> recommendEmployees(
            Long taskId, List<Long> requiredSkillIds) {

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Task not found"));

        validateAssignmentManagementAccess(task);

        Long currentUserId = securityUtils.getCurrentUserId();

        List<Long> skillIds = requiredSkillIds == null
                ? Collections.emptyList()
                : requiredSkillIds.stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

        if (!skillIds.isEmpty()) {

            long validSkills = skillRepository.findAllById(skillIds).size();

            if (validSkills != skillIds.size()) {
                throw new IllegalArgumentException(
                        "One or more required skill IDs are invalid");
            }
        }

        List<Employee> employees =
                employeeRepository.findByDepartment_NameIgnoreCase(
                        task.getDepartment());

        if (employees.isEmpty()) {
            return Collections.emptyList();
        }

        // Restrict candidates to project members for project tasks.
        if (task.getProjectId() != null) {

            employees = employees.stream()
                    .filter(employee ->
                            employee.getUserId() != null
                            && projectMemberRepository.existsByProjectIdAndUserId(
                                    task.getProjectId(),
                                    employee.getUserId()))
                    .collect(Collectors.toList());
        }

        // Further restrict TEAM_LEAD candidates to their own teams.
        if (securityUtils.isTeamLead()
                && task.getProjectId() != null) {

            List<Long> teamIds = getManagedTeamIdsForProject(
                    task.getProjectId(), currentUserId);

            employees = employees.stream()
                    .filter(employee ->
                            isEmployeeInTeams(employee.getUserId(), teamIds))
                    .collect(Collectors.toList());
        }

        if (employees.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> employeeIds = employees.stream()
                .map(Employee::getId)
                .collect(Collectors.toList());

        List<Long> userIds = employees.stream()
                .map(Employee::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (userIds.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, User> users = userRepository.findAllById(userIds)
                .stream()
                .collect(Collectors.toMap(User::getId, user -> user));

        List<EmployeeSkill> employeeSkills =
                employeeSkillRepository.findByEmployeeIdIn(employeeIds);

        Map<Long, Set<Long>> skillsByEmployee = new HashMap<>();

        for (EmployeeSkill employeeSkill : employeeSkills) {

            skillsByEmployee
                    .computeIfAbsent(
                            employeeSkill.getEmployeeId(),
                            key -> new HashSet<>())
                    .add(employeeSkill.getSkillId());
        }

        List<TaskStatus> activeStatuses = Arrays.asList(
                TaskStatus.PENDING,
                TaskStatus.IN_PROGRESS
        );

        List<TaskAssignmentRecommendationDTO> recommendations =
                new ArrayList<>();

        for (Employee employee : employees) {

            Long userId = employee.getUserId();

            if (userId == null || !users.containsKey(userId)) {
                continue;
            }

            if (!availabilityService.isEmployeeAvailable(
                    userId, LocalDate.now())) {
                continue;
            }

            Set<Long> employeeSkillIds = skillsByEmployee.getOrDefault(
                    employee.getId(),
                    Collections.emptySet());

            int matchingSkills = 0;

            for (Long skillId : skillIds) {

                if (employeeSkillIds.contains(skillId)) {
                    matchingSkills++;
                }
            }

            int totalRequiredSkills = skillIds.size();

            double skillPercentage = totalRequiredSkills == 0
                    ? 100.0
                    : matchingSkills * 100.0 / totalRequiredSkills;

            int activeTaskCount = assignmentRepository
                    .findByUserIdAndStatusIn(userId, activeStatuses)
                    .size();

            double workloadScore = 100.0 / (1 + activeTaskCount);

            double recommendationScore =
                    (skillPercentage * 0.70)
                    + (workloadScore * 0.30);

            User user = users.get(userId);

            recommendations.add(
                    new TaskAssignmentRecommendationDTO(
                            userId,
                            user.getName(),
                            matchingSkills,
                            totalRequiredSkills,
                            activeTaskCount,
                            Math.round(skillPercentage * 100.0) / 100.0,
                            Math.round(recommendationScore * 100.0) / 100.0,
                            true
                    )
            );
        }

        recommendations.sort(
                Comparator.comparingDouble(
                        TaskAssignmentRecommendationDTO::getRecommendationScore
                ).reversed()
        );

        return recommendations;
    }

    // ================= ASSIGN TASK =================

    @Transactional
    public TaskAssignedUser assignTask(Long taskId, Long userId) {

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Task not found"));

        validateAssignmentManagementAccess(task);

        if (userId == null) {
            throw new IllegalArgumentException(
                    "Employee user ID is required");
        }

        Employee employee = employeeRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Employee not found"));

        if (!Objects.equals(
                task.getDepartment(),
                employee.getDepartmentName())) {

            throw new IllegalArgumentException(
                    "Employee does not belong to the task department");
        }

        // Project membership validation.
        if (task.getProjectId() != null
                && !projectMemberRepository.existsByProjectIdAndUserId(
                        task.getProjectId(), userId)) {

            throw new IllegalArgumentException(
                    "Employee is not a member of this project");
        }

        // A TEAM_LEAD can assign only to members of their own team.
        if (securityUtils.isTeamLead()
                && task.getProjectId() != null) {

            Long currentUserId = securityUtils.getCurrentUserId();

            List<Long> teamIds = getManagedTeamIdsForProject(
                    task.getProjectId(), currentUserId);

            if (!isEmployeeInTeams(userId, teamIds)) {
                throw new AccessDeniedException(
                        "You can assign tasks only to employees in your own team");
            }
        }

        if (!availabilityService.isEmployeeAvailable(
                userId, LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Employee is currently unavailable");
        }

        if (assignmentRepository.findByTaskIdAndUserId(
                taskId, userId).isPresent()) {

            throw new IllegalArgumentException(
                    "Task is already assigned to this employee");
        }

        TaskAssignedUser assignment =
                new TaskAssignedUser(taskId, userId);

        assignment.setStatus(TaskStatus.PENDING);
        assignment.setProgress(0);

        return assignmentRepository.save(assignment);
    }

    // ================= EMPLOYEE ASSIGNMENTS =================

    @Transactional(readOnly = true)
    public List<TaskAssignedUser> getEmployeeAssignments(Long userId) {

        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null) {
            throw new AccessDeniedException("Authentication required");
        }

        if (!securityUtils.isAdmin()
                && !securityUtils.isOrganizer()
                && !securityUtils.isCollector()
                && !Objects.equals(currentUserId, userId)) {

            throw new AccessDeniedException(
                    "You can only view your own task assignments");
        }

        return assignmentRepository.findByUserId(userId);
    }

    // ================= UPDATE TASK PROGRESS =================

    @Transactional
    public TaskAssignedUser updateTaskProgress(
            Long assignmentId,
            Long userId,
            TaskProgressUpdateDTO request) {

        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null
                || !Objects.equals(currentUserId, userId)) {

            throw new AccessDeniedException(
                    "You can only update your own task progress");
        }

        TaskAssignedUser assignment = assignmentRepository
                .findById(assignmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Task assignment not found"));

        if (!Objects.equals(assignment.getUserId(), currentUserId)) {
            throw new AccessDeniedException(
                    "You are not authorized to update this assignment");
        }

        Task task = taskRepository.findById(assignment.getTaskId())
                .orElseThrow(() -> new IllegalArgumentException("Task not found"));
        if (securityUtils.isEmployee()
                && task.getProjectId() != null
                && !projectMemberRepository.existsByProjectIdAndUserId(
                        task.getProjectId(), currentUserId)) {
            throw new AccessDeniedException(
                    "Project membership is required to update this project task");
        }

        if (request == null
                || request.getProgress() == null
                || request.getProgress() < 0
                || request.getProgress() > 100) {

            throw new IllegalArgumentException(
                    "Progress must be between 0 and 100");
        }

        assignment.setProgress(request.getProgress());
        assignment.setProgressNotes(request.getProgressNotes());

        if (request.getProgress() == 0) {
            assignment.setStatus(TaskStatus.PENDING);
        } else if (request.getProgress() == 100) {
            assignment.setStatus(TaskStatus.COMPLETED);
        } else {
            assignment.setStatus(TaskStatus.IN_PROGRESS);
        }

        return assignmentRepository.save(assignment);
    }
}
