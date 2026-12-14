
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.entity.Team;
import com.meetingtaskpanner_backend.entity.TeamMember;
import com.meetingtaskpanner_backend.entity.Role;
import com.meetingtaskpanner_backend.repository.TeamMemberRepository;
import com.meetingtaskpanner_backend.repository.TeamRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.util.SecurityUtils;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class TeamMemberService {

    private final TeamMemberRepository teamMemberRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    public TeamMemberService(
            TeamMemberRepository teamMemberRepository,
            TeamRepository teamRepository,
            UserRepository userRepository,
            SecurityUtils securityUtils) {

        this.teamMemberRepository = teamMemberRepository;
        this.teamRepository = teamRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    // ADD A USER TO A TEAM
    public TeamMember addMember(TeamMember member) {

        if (member == null
                || member.getTeamId() == null
                || member.getUserId() == null) {

            throw new IllegalArgumentException(
                    "Team ID and User ID are required");
        }

        Team team = getTeam(member.getTeamId());

        validateTeamManagementAccess(team);

        // Only active employees can be added as team members.
        if (userRepository.findByIdAndRole(
                member.getUserId(), Role.EMPLOYEE).isEmpty()) {

            throw new IllegalArgumentException(
                    "Only active employees can be added as team members");
        }

        if (teamMemberRepository.existsByTeamIdAndUserId(
                member.getTeamId(), member.getUserId())) {

            throw new IllegalArgumentException(
                    "User is already a member of this team");
        }

        member.setId(null);

        return teamMemberRepository.save(member);
    }

    // GET ALL MEMBERS OF A TEAM
    @Transactional(readOnly = true)
    public List<TeamMember> getTeamMembers(Long teamId) {

        requireAuthenticatedRead();
        getTeam(teamId);

        return teamMemberRepository.findByTeamId(teamId);
    }

    // GET ALL TEAMS OF A USER
    @Transactional(readOnly = true)
    public List<TeamMember> getUserTeams(Long userId) {

        requireAuthenticatedRead();

        if (userId == null || !userRepository.existsById(userId)) {
            throw new IllegalArgumentException("User not found");
        }

        return teamMemberRepository.findByUserId(userId);
    }

    // REMOVE A USER FROM A TEAM
    public void removeMember(Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Team membership ID is required");
        }

        TeamMember member = teamMemberRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Team membership not found"));

        Team team = getTeam(member.getTeamId());

        validateTeamManagementAccess(team);

        teamMemberRepository.delete(member);
    }

    // FIND TEAM
    private Team getTeam(Long teamId) {

        if (teamId == null) {
            throw new IllegalArgumentException("Team ID is required");
        }

        return teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Team not found"));
    }

    // CHECK TEAM MANAGEMENT PERMISSIONS
    private void validateTeamManagementAccess(Team team) {

        if (isAdminOrOrganizer()) {
            return;
        }

        Long currentUserId = securityUtils.getCurrentUserId();

        boolean isTeamLead =
                securityUtils.isTeamLead()
                && Objects.equals(currentUserId, team.getTeamLeadUserId());

        if (!isTeamLead) {
            throw new AccessDeniedException(
                    "Only ADMIN, ORGANIZER, or this team's TEAM_LEAD can manage members");
        }
    }

    private void requireAuthenticatedRead() {
        if (securityUtils.getCurrentUserId() == null) {
            throw new AccessDeniedException("Authentication is required");
        }
    }

    // ADMIN AND ORGANIZER CAN MANAGE ALL TEAMS
    private boolean isAdminOrOrganizer() {

        return securityUtils.isAdmin()
                || securityUtils.isOrganizer();
    }
}
