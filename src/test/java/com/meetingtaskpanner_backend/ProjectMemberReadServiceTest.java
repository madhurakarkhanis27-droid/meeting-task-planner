package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.entity.Project;
import com.meetingtaskpanner_backend.entity.ProjectMember;
import com.meetingtaskpanner_backend.entity.Role;
import com.meetingtaskpanner_backend.repository.ProjectMemberRepository;
import com.meetingtaskpanner_backend.repository.ProjectRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.service.ProjectMemberService;
import com.meetingtaskpanner_backend.util.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectMemberReadServiceTest {
    @Mock ProjectMemberRepository projectMemberRepository;
    @Mock ProjectRepository projectRepository;
    @Mock UserRepository userRepository;
    @Mock SecurityUtils securityUtils;
    @InjectMocks ProjectMemberService projectMemberService;

    @ParameterizedTest
    @EnumSource(Role.class)
    void everyAuthenticatedRoleCanReadEveryProjectMember(Role role) {
        Project project = new Project(); project.setId(8L);
        List<ProjectMember> members = List.of(new ProjectMember());
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(projectRepository.findById(8L)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectId(8L)).thenReturn(members);

        assertSame(members, projectMemberService.getProjectMembers(8L));
        verify(projectMemberRepository).findByProjectId(8L);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void everyAuthenticatedRoleCanReadProjectMembershipsForAnyUser(Role role) {
        List<ProjectMember> memberships = List.of(new ProjectMember());
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(userRepository.existsById(51L)).thenReturn(true);
        when(projectMemberRepository.findByUserId(51L)).thenReturn(memberships);

        assertSame(memberships, projectMemberService.getUserProjects(51L));
    }

    @Test
    void projectMemberReadRequiresAuthentication() {
        when(securityUtils.getCurrentUserId()).thenReturn(null);
        assertThrows(AccessDeniedException.class, () -> projectMemberService.getProjectMembers(8L));
        verify(projectMemberRepository, never()).findByProjectId(8L);
    }
}
