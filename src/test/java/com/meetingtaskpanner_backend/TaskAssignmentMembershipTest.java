package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.dto.TaskProgressUpdateDTO;
import com.meetingtaskpanner_backend.entity.Task;
import com.meetingtaskpanner_backend.entity.TaskAssignedUser;
import com.meetingtaskpanner_backend.repository.*;
import com.meetingtaskpanner_backend.service.AvailabilityService;
import com.meetingtaskpanner_backend.service.TaskAssignmentService;
import com.meetingtaskpanner_backend.util.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskAssignmentMembershipTest {
    @Mock TaskRepository taskRepository;
    @Mock EmployeeRepository employeeRepository;
    @Mock EmployeeSkillRepository employeeSkillRepository;
    @Mock UserRepository userRepository;
    @Mock TaskAssignedUserRepository assignmentRepository;
    @Mock SkillRepository skillRepository;
    @Mock AvailabilityService availabilityService;
    @Mock ProjectRepository projectRepository;
    @Mock ProjectMemberRepository projectMemberRepository;
    @Mock ProjectTeamRepository projectTeamRepository;
    @Mock TeamRepository teamRepository;
    @Mock TeamMemberRepository teamMemberRepository;
    @Mock MeetingRepository meetingRepository;
    @Mock SecurityUtils securityUtils;
    @InjectMocks TaskAssignmentService taskAssignmentService;

    @Test
    void nonMemberEmployeeCannotUpdateOwnProjectAssignmentProgress() {
        Task task = projectTask();
        TaskAssignedUser assignment = assignment();
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(securityUtils.isEmployee()).thenReturn(true);
        when(assignmentRepository.findById(1L)).thenReturn(Optional.of(assignment));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(task));
        when(projectMemberRepository.existsByProjectIdAndUserId(3L, 44L)).thenReturn(false);

        assertThrows(AccessDeniedException.class,
                () -> taskAssignmentService.updateTaskProgress(1L, 44L, progress(35)));
        verify(assignmentRepository, never()).save(any(TaskAssignedUser.class));
    }

    @Test
    void projectMemberEmployeeCanUpdateOwnProjectAssignmentProgress() {
        Task task = projectTask();
        TaskAssignedUser assignment = assignment();
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(securityUtils.isEmployee()).thenReturn(true);
        when(assignmentRepository.findById(1L)).thenReturn(Optional.of(assignment));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(task));
        when(projectMemberRepository.existsByProjectIdAndUserId(3L, 44L)).thenReturn(true);
        when(assignmentRepository.save(assignment)).thenReturn(assignment);

        taskAssignmentService.updateTaskProgress(1L, 44L, progress(35));

        verify(assignmentRepository).save(assignment);
    }

    private Task projectTask() { Task task = new Task(); task.setId(2L); task.setProjectId(3L); return task; }
    private TaskAssignedUser assignment() { TaskAssignedUser row = new TaskAssignedUser(); row.setId(1L); row.setTaskId(2L); row.setUserId(44L); return row; }
    private TaskProgressUpdateDTO progress(int value) { TaskProgressUpdateDTO dto = new TaskProgressUpdateDTO(); dto.setProgress(value); return dto; }
}
