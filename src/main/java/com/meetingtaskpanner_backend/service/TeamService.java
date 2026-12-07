
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.entity.Team;
import com.meetingtaskpanner_backend.entity.Role;
import com.meetingtaskpanner_backend.repository.TeamRepository;
import com.meetingtaskpanner_backend.repository.TeamMemberRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.util.SecurityUtils;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class TeamService {

    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    public TeamService(
            TeamRepository teamRepository,
            TeamMemberRepository teamMemberRepository,
            UserRepository userRepository,
            SecurityUtils securityUtils) {

        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    // CREATE TEAM
    public Team createTeam(Team team) {

        if (!isAdminOrOrganizer()) {
            throw new AccessDeniedException(
                    "Only ADMIN or ORGANIZER can create teams");
        }

        validateTeam(team);

        if (teamRepository.existsByName(team.getName())) {
            throw new IllegalArgumentException(
                    "Team name already exists");
        }

        validateTeamLead(team.getTeamLeadUserId());

        team.setId(null);

        return teamRepository.save(team);
    }

    // GET ALL TEAMS
    @Transactional(readOnly = true)
    public List<Team> getAllTeams() {

        if (isAdminOrOrganizer()) {
            return teamRepository.findAll();
        }

        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null) {
            throw new AccessDeniedException("Authentication is required");
        }

        if (securityUtils.isTeamLead()) {
            return teamRepository.findAll().stream()
                    .filter(team ->
                            Objects.equals(
                                    team.getTeamLeadUserId(), currentUserId)
                            || teamMemberRepository.existsByTeamIdAndUserId(
                                    team.getId(), currentUserId))
                    .toList();
        }

        if (securityUtils.isEmployee()) {
            return teamMemberRepository.findByUserId(currentUserId)
                    .stream()
                    .map(member -> teamRepository.findById(member.getTeamId())
                            .orElse(null))
                    .filter(Objects::nonNull)
                    .toList();
        }

        throw new AccessDeniedException(
                "You are not authorized to view teams");
    }

    // GET TEAM BY ID
    @Transactional(readOnly = true)
    public Team getTeamById(Long id) {

        if (id == null) {
            throw new IllegalArgumentException("Team ID is required");
        }

        Team team = teamRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Team not found with ID: " + id));

        if (isAdminOrOrganizer()) {
            return team;
        }

        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null) {
            throw new AccessDeniedException("Authentication is required");
        }

        boolean isTeamLead = securityUtils.isTeamLead()
                && Objects.equals(
                        team.getTeamLeadUserId(), currentUserId);

        boolean isMember =
                teamMemberRepository.existsByTeamIdAndUserId(
                        id, currentUserId);

        if (!isTeamLead && !isMember) {
            throw new AccessDeniedException(
                    "You are not authorized to view this team");
        }

        return team;
    }

    // UPDATE TEAM
    public Team updateTeam(Long id, Team updatedTeam) {

        validateTeam(updatedTeam);

        Team existingTeam = getTeamById(id);

        Long currentUserId = securityUtils.getCurrentUserId();

        boolean isAdminOrOrganizer = isAdminOrOrganizer();

        boolean isOwnTeamLead =
                securityUtils.isTeamLead()
                && Objects.equals(
                        existingTeam.getTeamLeadUserId(),
                        currentUserId);

        if (!isAdminOrOrganizer && !isOwnTeamLead) {
            throw new AccessDeniedException(
                    "You are not authorized to update this team");
        }

        if (!existingTeam.getName().equalsIgnoreCase(
                updatedTeam.getName())
                && teamRepository.existsByName(updatedTeam.getName())) {

            throw new IllegalArgumentException(
                    "Team name already exists");
        }

        existingTeam.setName(updatedTeam.getName());
        existingTeam.setDescription(updatedTeam.getDescription());

        // Only ADMIN and ORGANIZER can change the team lead.
        if (isAdminOrOrganizer) {
            validateTeamLead(updatedTeam.getTeamLeadUserId());

            existingTeam.setTeamLeadUserId(
                    updatedTeam.getTeamLeadUserId());
        }

        return teamRepository.save(existingTeam);
    }

    // VALIDATE TEAM DETAILS
    private void validateTeam(Team team) {

        if (team == null
                || team.getName() == null
                || team.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "Team name is required");
        }

        if (team.getName().length() > 150) {
            throw new IllegalArgumentException(
                    "Team name cannot exceed 150 characters");
        }
    }

    // VALIDATE TEAM LEAD
    private void validateTeamLead(Long teamLeadUserId) {

        if (teamLeadUserId == null) {
            return;
        }

        if (userRepository.findByIdAndRole(
                teamLeadUserId, Role.TEAM_LEAD).isEmpty()) {

            throw new IllegalArgumentException(
                    "Selected user does not exist or is not an active TEAM_LEAD");
        }
    }

    // CHECK ADMIN OR ORGANIZER
    private boolean isAdminOrOrganizer() {

        return securityUtils.isAdmin()
                || securityUtils.isOrganizer();
    }
}
