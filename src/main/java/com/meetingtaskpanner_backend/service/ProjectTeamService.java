
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.entity.Project;
import com.meetingtaskpanner_backend.entity.ProjectTeam;
import com.meetingtaskpanner_backend.repository.ProjectTeamRepository;
import com.meetingtaskpanner_backend.repository.ProjectRepository;
import com.meetingtaskpanner_backend.repository.TeamRepository;
import com.meetingtaskpanner_backend.util.SecurityUtils;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProjectTeamService {

    private final ProjectTeamRepository projectTeamRepository;
    private final ProjectRepository projectRepository;
    private final TeamRepository teamRepository;
    private final SecurityUtils securityUtils;

    public ProjectTeamService(
            ProjectTeamRepository projectTeamRepository,
            ProjectRepository projectRepository,
            TeamRepository teamRepository,
            SecurityUtils securityUtils) {

        this.projectTeamRepository = projectTeamRepository;
        this.projectRepository = projectRepository;
        this.teamRepository = teamRepository;
        this.securityUtils = securityUtils;
    }

    // Validate whether the current user can manage a project's teams.
    private void validateProjectManagerAccess(Long projectId) {

        if (projectId == null) {
            throw new IllegalArgumentException("Project ID is required");
        }

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Project not found"));

        if (securityUtils.isAdmin() || securityUtils.isOrganizer()) {
            return;
        }

        if (securityUtils.isProjectManager()
                && Objects.equals(
                        project.getManagerId(),
                        securityUtils.getCurrentUserId())) {
            return;
        }

        throw new AccessDeniedException(
                "You are not authorized to manage teams for this project");
    }

    // Assign a team to a project.
    public ProjectTeam assignTeam(Long projectId, Long teamId) {

        if (projectId == null || teamId == null) {
            throw new IllegalArgumentException(
                    "Project ID and Team ID are required");
        }

        validateProjectManagerAccess(projectId);

        if (!teamRepository.existsById(teamId)) {
            throw new IllegalArgumentException("Team not found");
        }

        if (projectTeamRepository.existsByProjectIdAndTeamId(
                projectId, teamId)) {
            throw new IllegalArgumentException(
                    "Team is already assigned to this project");
        }

        ProjectTeam projectTeam = new ProjectTeam();
        projectTeam.setId(null);
        projectTeam.setProjectId(projectId);
        projectTeam.setTeamId(teamId);

        return projectTeamRepository.save(projectTeam);
    }

    // View teams assigned to a project.
    // Only Admin, Organizer or the project's own Project Manager can view.
    @Transactional(readOnly = true)
    public List<ProjectTeam> getProjectTeams(Long projectId) {

        validateProjectManagerAccess(projectId);

        return projectTeamRepository.findByProjectId(projectId);
    }

    // View projects linked to a team.
    // Admin and Organizer can view all mappings.
    // Project Managers can view only their own projects.
    @Transactional(readOnly = true)
    public List<ProjectTeam> getTeamProjects(Long teamId) {

        if (teamId == null) {
            throw new IllegalArgumentException("Team ID is required");
        }

        if (!teamRepository.existsById(teamId)) {
            throw new IllegalArgumentException("Team not found");
        }

        List<ProjectTeam> mappings =
                projectTeamRepository.findByTeamId(teamId);

        if (securityUtils.isAdmin() || securityUtils.isOrganizer()) {
            return mappings;
        }

        if (!securityUtils.isProjectManager()) {
            throw new AccessDeniedException(
                    "You are not authorized to view these project-team mappings");
        }

        Long managerId = securityUtils.getCurrentUserId();

        return mappings.stream()
                .filter(mapping ->
                        projectRepository.findById(mapping.getProjectId())
                                .map(project ->
                                        Objects.equals(
                                                project.getManagerId(),
                                                managerId))
                                .orElse(false))
                .collect(Collectors.toList());
    }

    // Remove a team assignment from a project.
    public void removeTeamAssignment(Long assignmentId) {

        if (assignmentId == null) {
            throw new IllegalArgumentException(
                    "Assignment ID is required");
        }

        ProjectTeam assignment = projectTeamRepository.findById(assignmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Project-team assignment not found"));

        validateProjectManagerAccess(assignment.getProjectId());

        projectTeamRepository.delete(assignment);
    }
}
