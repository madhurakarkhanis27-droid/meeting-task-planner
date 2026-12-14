package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.dto.TaskDTO;
import com.meetingtaskpanner_backend.entity.*;
import com.meetingtaskpanner_backend.repository.*;
import com.meetingtaskpanner_backend.service.TaskService;
import com.meetingtaskpanner_backend.service.UserLogService;
import com.meetingtaskpanner_backend.util.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectTaskManagementTest {
    @Mock TaskRepository taskRepository;
    @Mock MeetingRepository meetingRepository;
    @Mock UserRepository userRepository;
    @Mock EmployeeRepository employeeRepository;
    @Mock TaskAssignedUserRepository assignments;
    @Mock MeetingNoteRepository meetingNoteRepository;
    @Mock UserLogService userLogService;
    @Mock SecurityUtils securityUtils;
    @Mock ProjectRepository projectRepository;
    @Mock ProjectMemberRepository projectMemberRepository;
    @Mock ProjectTeamRepository projectTeamRepository;
    @Mock TeamRepository teamRepository;
    @Mock TeamMemberRepository teamMemberRepository;
    @InjectMocks TaskService taskService;

    @Test
    void everyAuthenticatedRoleCanReadAllProjectTasksAndAssigneeNames() {
        Project project = project();
        Task task = task();
        User first = user(11L, "Asha");
        User second = user(12L, "Ravi");
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(projectRepository.findById(2L)).thenReturn(Optional.of(project));
        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(task));
        when(assignments.findByTaskId(7L)).thenReturn(List.of(assignment(11L), assignment(12L)));
        when(userRepository.findAllById(List.of(11L, 12L))).thenReturn(List.of(first, second));

        List<TaskDTO> result = taskService.getTasksByProject(2L);

        assertEquals(1, result.size());
        assertEquals(List.of(11L, 12L), result.get(0).getAssignedUsers().stream().map(u -> u.getId()).toList());
        verify(projectMemberRepository, never()).existsByProjectIdAndUserId(2L, 44L);
    }

    @Test
    void employeeCannotEditOrReassignProjectTasks() {
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task()));
        when(projectRepository.findById(2L)).thenReturn(Optional.of(project()));

        TaskDTO request = new TaskDTO();
        request.setTitle("Changed title");
        request.setDescription("Changed description");

        assertThrows(AccessDeniedException.class, () -> taskService.updateProjectTask(7L, request));
        verify(taskRepository, never()).save(any(Task.class));
        verify(assignments, never()).deleteByTaskId(7L);
    }

    @Test
    void projectManagerCanUpdateTaskAndAssignMultipleProjectMembers() {
        Project project = project();
        Task task = task();
        User first = user(11L, "Asha");
        User second = user(12L, "Ravi");
        when(securityUtils.getCurrentUserId()).thenReturn(5L);
        when(securityUtils.isProjectManager()).thenReturn(true);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(projectRepository.findById(2L)).thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProjectIdAndUserId(2L, 11L)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(2L, 12L)).thenReturn(true);
        when(userRepository.findById(11L)).thenReturn(Optional.of(first));
        when(userRepository.findById(12L)).thenReturn(Optional.of(second));
        when(taskRepository.save(task)).thenReturn(task);
        when(assignments.findByTaskId(7L)).thenReturn(List.of(assignment(11L), assignment(12L)));
        when(userRepository.findAllById(anyList())).thenReturn(List.of(first, second));

        TaskDTO request = new TaskDTO();
        request.setTitle("Updated task");
        request.setDescription("Updated description");
        request.setPriority("HIGH");
        request.setDeadline(LocalDate.of(2027, 1, 10));
        request.setAssignedUserIds(List.of(11L, 12L));

        TaskDTO result = taskService.updateProjectTask(7L, request);

        assertEquals("Updated task", result.getTitle());
        assertEquals("HIGH", result.getPriority());
        assertEquals(2, result.getAssignedUsers().size());
        verify(assignments).deleteByTaskId(7L);
        verify(assignments, times(2)).save(any(TaskAssignedUser.class));
    }

    @Test
    void assignedTeamLeadCanUpdateTaskAndAssignOnlyTheirTeamMembers() {
        Project project = project();
        Task task = task();
        Team team = new Team(); team.setId(3L); team.setTeamLeadUserId(9L);
        ProjectTeam projectTeam = new ProjectTeam(); projectTeam.setProjectId(2L); projectTeam.setTeamId(3L);
        User target = user(12L, "Ravi");
        when(securityUtils.getCurrentUserId()).thenReturn(9L);
        when(securityUtils.isTeamLead()).thenReturn(true);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(projectRepository.findById(2L)).thenReturn(Optional.of(project));
        when(projectTeamRepository.findByProjectId(2L)).thenReturn(List.of(projectTeam));
        when(teamRepository.findById(3L)).thenReturn(Optional.of(team));
        when(projectMemberRepository.existsByProjectIdAndUserId(2L, 12L)).thenReturn(true);
        when(teamMemberRepository.existsByTeamIdAndUserId(3L, 12L)).thenReturn(true);
        when(userRepository.findById(12L)).thenReturn(Optional.of(target));
        when(taskRepository.save(task)).thenReturn(task);
        when(assignments.findByTaskId(7L)).thenReturn(List.of(assignment(12L)));
        when(userRepository.findAllById(anyList())).thenReturn(List.of(target));

        TaskDTO request = new TaskDTO();
        request.setTitle("Team task"); request.setDescription("Updated by the assigned lead");
        request.setAssignedUserIds(List.of(12L));

        TaskDTO result = taskService.updateProjectTask(7L, request);

        assertEquals("Team task", result.getTitle());
        verify(teamMemberRepository).existsByTeamIdAndUserId(3L, 12L);
        verify(assignments).save(any(TaskAssignedUser.class));
    }

    @Test
    void projectMemberEmployeeCanUpdateOwnAssignedTaskProgress() {
        Task task = task();
        TaskAssignedUser ownAssignment = assignment(44L);
        User employee = user(44L, "Asha");
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(securityUtils.isEmployee()).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(2L, 44L)).thenReturn(true);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(assignments.findByTaskIdAndUserId(7L, 44L)).thenReturn(Optional.of(ownAssignment));
        when(assignments.findByTaskId(7L)).thenReturn(List.of(ownAssignment));
        when(projectRepository.findById(2L)).thenReturn(Optional.of(project()));
        when(userRepository.findAllById(List.of(44L))).thenReturn(List.of(employee));
        when(taskRepository.save(task)).thenReturn(task);

        TaskDTO update = new TaskDTO(); update.setProgress(45);
        TaskDTO result = taskService.updateTaskProgress(7L, update);

        assertEquals(45, ownAssignment.getProgress());
        assertEquals("IN_PROGRESS", ownAssignment.getStatus().name());
        assertEquals(1, result.getAssignedUsers().size());
        verify(assignments).save(ownAssignment);

        taskService.updateTaskStatus(7L, "COMPLETED");
        assertEquals("COMPLETED", ownAssignment.getStatus().name());
        assertEquals(100, ownAssignment.getProgress());
    }

    @Test
    void nonMemberEmployeeCannotUpdateAnAssignedProjectTask() {
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(securityUtils.isEmployee()).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(2L, 44L)).thenReturn(false);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task()));

        TaskDTO update = new TaskDTO(); update.setProgress(25);
        assertThrows(AccessDeniedException.class, () -> taskService.updateTaskProgress(7L, update));
        verify(assignments, never()).findByTaskIdAndUserId(7L, 44L);
        verify(assignments, never()).save(any(TaskAssignedUser.class));
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void employeeCannotUpdateAnotherEmployeesAssignment() {
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(securityUtils.isEmployee()).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(2L, 44L)).thenReturn(true);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task()));
        when(assignments.findByTaskIdAndUserId(7L, 44L)).thenReturn(Optional.empty());

        TaskDTO update = new TaskDTO(); update.setProgress(25);
        assertThrows(AccessDeniedException.class, () -> taskService.updateTaskProgress(7L, update));
        verify(assignments, never()).save(any(TaskAssignedUser.class));
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void employeeCannotCreateReassignOrDeleteProjectTasks() {
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task()));
        when(projectRepository.findById(2L)).thenReturn(Optional.of(project()));
        TaskDTO createRequest = new TaskDTO(); createRequest.setTitle("Unauthorized");

        assertThrows(AccessDeniedException.class, () -> taskService.createProjectTask(2L, createRequest));
        assertThrows(AccessDeniedException.class, () -> taskService.handoverTask(7L, 12L));
        assertThrows(AccessDeniedException.class, () -> taskService.deleteTask(7L));
        verify(taskRepository, never()).save(any(Task.class));
        verify(taskRepository, never()).deleteById(7L);
        verify(assignments, never()).deleteByTaskId(7L);
        verify(assignments, never()).save(any(TaskAssignedUser.class));
    }

    private Project project() {
        Project project = new Project(); project.setId(2L); project.setName("Apollo"); project.setManagerId(5L); return project;
    }
    private Task task() {
        Task task = new Task(); task.setId(7L); task.setProjectId(2L); task.setTitle("Task"); task.setDescription("Description"); task.setPriority(TaskPriority.MEDIUM); task.setStatus(TaskStatus.PENDING); task.setDeadline(LocalDate.of(2027, 1, 1)); return task;
    }
    private TaskAssignedUser assignment(Long userId) {
        TaskAssignedUser assignment = new TaskAssignedUser(); assignment.setTaskId(7L); assignment.setUserId(userId); assignment.setStatus(TaskStatus.PENDING); assignment.setProgress(0); return assignment;
    }
    private User user(Long id, String name) {
        User user = new User(); user.setId(id); user.setName(name); user.setEmail(name.toLowerCase() + "@example.com"); return user;
    }
}
