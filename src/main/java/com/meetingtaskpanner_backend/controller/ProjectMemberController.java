
package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.entity.ProjectMember;
import com.meetingtaskpanner_backend.service.ProjectMemberService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/project-members")
@CrossOrigin(origins = "*")
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;

    public ProjectMemberController(
            ProjectMemberService projectMemberService) {

        this.projectMemberService = projectMemberService;
    }

    // ADD MEMBER TO PROJECT
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER', 'PROJECT_MANAGER')")
    public ResponseEntity<ProjectMember> addMember(
            @RequestBody ProjectMember member) {

        ProjectMember savedMember =
                projectMemberService.addMember(member);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(savedMember);
    }

    // GET ALL MEMBERS OF A PROJECT
    @GetMapping("/project/{projectId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ProjectMember>> getProjectMembers(
            @PathVariable Long projectId) {

        return ResponseEntity.ok(
                projectMemberService.getProjectMembers(projectId));
    }

    // GET ALL PROJECTS OF A USER
    @GetMapping("/user/{userId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ProjectMember>> getUserProjects(
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                projectMemberService.getUserProjects(userId));
    }

    // REMOVE MEMBER FROM PROJECT
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER', 'PROJECT_MANAGER')")
    public ResponseEntity<Void> removeMember(
            @PathVariable Long id) {

        projectMemberService.removeMember(id);

        return ResponseEntity.noContent().build();
    }
}
