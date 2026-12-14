package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.entity.Role;
import com.meetingtaskpanner_backend.entity.Team;
import com.meetingtaskpanner_backend.entity.TeamMember;
import com.meetingtaskpanner_backend.repository.TeamMemberRepository;
import com.meetingtaskpanner_backend.repository.TeamRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.service.TeamMemberService;
import com.meetingtaskpanner_backend.service.TeamService;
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
class TeamVisibilityServiceTest {
    @Mock TeamRepository teamRepository;
    @Mock TeamMemberRepository teamMemberRepository;
    @Mock UserRepository userRepository;
    @Mock SecurityUtils securityUtils;
    @InjectMocks TeamService teamService;
    @InjectMocks TeamMemberService teamMemberService;

    @ParameterizedTest
    @EnumSource(Role.class)
    void everyAuthenticatedRoleCanReadAllTeams(Role role) {
        List<Team> teams = List.of(team(3L));
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(teamRepository.findAll()).thenReturn(teams);

        assertSame(teams, teamService.getAllTeams());
        verify(teamRepository).findAll();
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void everyAuthenticatedRoleCanReadEveryTeamMember(Role role) {
        List<TeamMember> members = List.of(member(3L, 51L));
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(teamRepository.findById(3L)).thenReturn(Optional.of(team(3L)));
        when(teamMemberRepository.findByTeamId(3L)).thenReturn(members);

        assertSame(members, teamMemberService.getTeamMembers(3L));
        verify(teamMemberRepository).findByTeamId(3L);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void everyAuthenticatedRoleCanReadTeamsForAnyUser(Role role) {
        List<TeamMember> memberships = List.of(member(3L, 51L));
        when(securityUtils.getCurrentUserId()).thenReturn(44L);
        when(userRepository.existsById(51L)).thenReturn(true);
        when(teamMemberRepository.findByUserId(51L)).thenReturn(memberships);

        assertSame(memberships, teamMemberService.getUserTeams(51L));
    }

    @Test
    void teamAndTeamMemberReadsRequireAuthentication() {
        when(securityUtils.getCurrentUserId()).thenReturn(null);
        assertThrows(AccessDeniedException.class, teamService::getAllTeams);
        assertThrows(AccessDeniedException.class, () -> teamMemberService.getTeamMembers(3L));
        verify(teamRepository, never()).findAll();
    }

    private Team team(Long id) { Team team = new Team(); team.setId(id); team.setName("Platform"); return team; }
    private TeamMember member(Long teamId, Long userId) { TeamMember member = new TeamMember(); member.setTeamId(teamId); member.setUserId(userId); return member; }
}
