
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

    // Every authenticated user can view all teams assigned to a project.
    @Transactional(readOnly = true)
    public List<ProjectTeam> getProjectTeams(Long projectId) {

        requireAuthenticatedRead();
        if (projectId == null) {
            throw new IllegalArgumentException("Project ID is required");
        }
        projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));

        return projectTeamRepository.findByProjectId(projectId);
    }

    // View projects linked to a team. The controller restricts this read
    // endpoint to authenticated users, who may all view every assignment.
    @Transactional(readOnly = true)
    public List<ProjectTeam> getTeamProjects(Long teamId) {

        requireAuthenticatedRead();

        if (teamId == null) {
            throw new IllegalArgumentException("Team ID is required");
        }

        if (!teamRepository.existsById(teamId)) {
            throw new IllegalArgumentException("Team not found");
        }

        return projectTeamRepository.findByTeamId(teamId);
    }

    private void requireAuthenticatedRead() {
        if (securityUtils.getCurrentUserId() == null) {
            throw new AccessDeniedException("Authentication is required");
        }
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
