
package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.entity.ProjectTeam;
import com.meetingtaskpanner_backend.service.ProjectTeamService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/project-teams")
@CrossOrigin(origins = "*")
public class ProjectTeamController {

    private final ProjectTeamService projectTeamService;

    public ProjectTeamController(ProjectTeamService projectTeamService) {
        this.projectTeamService = projectTeamService;
    }

    // Assign team to project
    @PostMapping
    @PreAuthorize("hasAnyRole('PROJECT_MANAGER', 'ADMIN', 'ORGANIZER')")
    public ResponseEntity<ProjectTeam> assignTeam(
            @RequestBody ProjectTeam projectTeam) {

        ProjectTeam savedAssignment =
                projectTeamService.assignTeam(
                        projectTeam.getProjectId(),
                        projectTeam.getTeamId()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(savedAssignment);
    }

    // Get teams assigned to a project
    @GetMapping("/project/{projectId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ProjectTeam>> getProjectTeams(
            @PathVariable Long projectId) {

        return ResponseEntity.ok(
                projectTeamService.getProjectTeams(projectId));
    }

    // Get projects assigned to a team
    @GetMapping("/team/{teamId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ProjectTeam>> getTeamProjects(
            @PathVariable Long teamId) {

        return ResponseEntity.ok(
                projectTeamService.getTeamProjects(teamId));
    }

    // Remove team from project
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('PROJECT_MANAGER', 'ADMIN', 'ORGANIZER')")
    public ResponseEntity<Void> removeTeamAssignment(
            @PathVariable Long id) {

        projectTeamService.removeTeamAssignment(id);

        return ResponseEntity.noContent().build();
    }
}
