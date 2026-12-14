package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.entity.Project;
import com.meetingtaskpanner_backend.entity.Role;
import com.meetingtaskpanner_backend.repository.ProjectRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.service.ProjectService;
import com.meetingtaskpanner_backend.util.SecurityUtils;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;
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
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private ProjectService projectService;

    @ParameterizedTest
    @EnumSource(Role.class)
    void getAllProjectsReturnsAllCompanyProjectsToEveryAuthenticatedRole(Role role) {
        authenticateAs(role);
        List<Project> allProjects = List.of(project(1L), project(2L));
        when(projectRepository.findAll()).thenReturn(allProjects);

        List<Project> result = projectService.getAllProjects();

        assertSame(allProjects, result);
        verify(projectRepository).findAll();
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void getProjectByIdAllowsEveryAuthenticatedRole(Role role) {
        authenticateAs(role);
        Project project = project(7L);
        when(projectRepository.findById(7L)).thenReturn(Optional.of(project));

        Project result = projectService.getProjectById(7L);

        assertSame(project, result);
        verify(projectRepository).findById(7L);
    }

    @Test
    void getAllProjectsRequiresAuthentication() {
        when(securityUtils.getCurrentUserId()).thenReturn(null);

        assertThrows(AccessDeniedException.class, projectService::getAllProjects);
        verify(projectRepository, never()).findAll();
    }

    @Test
    void getProjectByIdRequiresAuthenticationBeforeLookingUpProject() {
        when(securityUtils.getCurrentUserId()).thenReturn(null);

        assertThrows(AccessDeniedException.class, () -> projectService.getProjectById(7L));
        verify(projectRepository, never()).findById(7L);
    }

    @Test
    void employeeCannotCreateProject() {
        authenticateAs(Role.EMPLOYEE);

        assertThrows(AccessDeniedException.class,
                () -> projectService.createProject(new Project()));
        verify(projectRepository, never()).save(any(Project.class));
    }

    @Test
    void employeeCannotUpdateProject() {
        authenticateAs(Role.EMPLOYEE);
        when(projectRepository.findById(7L)).thenReturn(Optional.of(project(7L)));

        assertThrows(AccessDeniedException.class,
                () -> projectService.updateProject(7L, new Project()));
        verify(projectRepository, never()).save(any(Project.class));
    }

    private void authenticateAs(Role role) {
        lenient().when(securityUtils.getCurrentUserId()).thenReturn(42L);
        lenient().when(securityUtils.isAdmin()).thenReturn(role == Role.ADMIN);
        lenient().when(securityUtils.isOrganizer()).thenReturn(role == Role.ORGANIZER);
        lenient().when(securityUtils.isHOD()).thenReturn(role == Role.HOD);
        lenient().when(securityUtils.isProjectManager()).thenReturn(role == Role.PROJECT_MANAGER);
        lenient().when(securityUtils.isTeamLead()).thenReturn(role == Role.TEAM_LEAD);
        lenient().when(securityUtils.isEmployee()).thenReturn(role == Role.EMPLOYEE);
    }

    private Project project(Long id) {
        Project project = new Project();
        project.setId(id);
        project.setName("Project " + id);
        return project;
    }
}
