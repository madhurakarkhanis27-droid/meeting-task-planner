package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.entity.Project;
import com.meetingtaskpanner_backend.entity.ProjectTeam;
import com.meetingtaskpanner_backend.entity.Role;
import com.meetingtaskpanner_backend.repository.ProjectRepository;
import com.meetingtaskpanner_backend.repository.ProjectTeamRepository;
import com.meetingtaskpanner_backend.repository.TeamRepository;
import com.meetingtaskpanner_backend.service.ProjectTeamService;
import com.meetingtaskpanner_backend.util.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectTeamServiceTest {

    @Mock
    private ProjectTeamRepository projectTeamRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private ProjectTeamService projectTeamService;

    @Test
    void getTeamProjectsReturnsEveryMappingWithoutRoleFiltering() {
        List<ProjectTeam> assignments = List.of(assignment(11L), assignment(12L));
        when(securityUtils.getCurrentUserId()).thenReturn(42L);
        when(teamRepository.existsById(5L)).thenReturn(true);
        when(projectTeamRepository.findByTeamId(5L)).thenReturn(assignments);

        List<ProjectTeam> result = projectTeamService.getTeamProjects(5L);

        assertSame(assignments, result);
        verify(projectTeamRepository).findByTeamId(5L);
        verify(projectRepository, never()).findById(any());
        verify(securityUtils, never()).isAdmin();
        verify(securityUtils, never()).isProjectManager();
        verify(securityUtils, never()).isOrganizer();
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void getProjectTeamsReturnsAssignmentsToEveryAuthenticatedRole(Role role) {
        Project project = new Project(); project.setId(7L);
        List<ProjectTeam> assignments = List.of(assignment(7L));
        when(securityUtils.getCurrentUserId()).thenReturn(42L);
        when(projectRepository.findById(7L)).thenReturn(Optional.of(project));
        when(projectTeamRepository.findByProjectId(7L)).thenReturn(assignments);

        assertSame(assignments, projectTeamService.getProjectTeams(7L));
        verify(projectTeamRepository).findByProjectId(7L);
        verify(securityUtils, never()).isAdmin();
        verify(securityUtils, never()).isProjectManager();
        verify(securityUtils, never()).isOrganizer();
    }

    @Test
    void projectTeamReadsRequireAuthentication() {
        when(securityUtils.getCurrentUserId()).thenReturn(null);
        assertThrows(AccessDeniedException.class, () -> projectTeamService.getProjectTeams(7L));
        assertThrows(AccessDeniedException.class, () -> projectTeamService.getTeamProjects(5L));
    }

    @Test
    void assignTeamRemainsForbiddenForEmployee() {
        Project project = new Project();
        project.setId(7L);
        project.setManagerId(42L);
        when(projectRepository.findById(7L)).thenReturn(Optional.of(project));

        assertThrows(AccessDeniedException.class,
                () -> projectTeamService.assignTeam(7L, 5L));
        verify(projectTeamRepository, never()).save(any(ProjectTeam.class));
    }

    @Test
    void removeTeamAssignmentRemainsForbiddenForEmployee() {
        ProjectTeam existingAssignment = assignment(11L);
        existingAssignment.setId(3L);
        existingAssignment.setProjectId(7L);
        Project project = new Project();
        project.setId(7L);
        project.setManagerId(42L);
        when(projectTeamRepository.findById(3L)).thenReturn(Optional.of(existingAssignment));
        when(projectRepository.findById(7L)).thenReturn(Optional.of(project));

        assertThrows(AccessDeniedException.class,
                () -> projectTeamService.removeTeamAssignment(3L));
        verify(projectTeamRepository, never()).delete(existingAssignment);
    }

    private ProjectTeam assignment(Long projectId) {
        ProjectTeam assignment = new ProjectTeam();
        assignment.setProjectId(projectId);
        assignment.setTeamId(5L);
        return assignment;
    }
}
