
package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.entity.TeamMember;
import com.meetingtaskpanner_backend.service.TeamMemberService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/team-members")
@CrossOrigin(origins = "*")
public class TeamMemberController {

    private final TeamMemberService teamMemberService;

    public TeamMemberController(TeamMemberService teamMemberService) {
        this.teamMemberService = teamMemberService;
    }

    // ADD MEMBER TO TEAM
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER', 'TEAM_LEAD')")
    public ResponseEntity<TeamMember> addMember(
            @RequestBody TeamMember member) {

        TeamMember savedMember =
                teamMemberService.addMember(member);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(savedMember);
    }

    // GET ALL MEMBERS OF A TEAM
    @GetMapping("/team/{teamId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<TeamMember>> getTeamMembers(
            @PathVariable Long teamId) {

        return ResponseEntity.ok(
                teamMemberService.getTeamMembers(teamId));
    }

    // GET ALL TEAMS OF A USER
    @GetMapping("/user/{userId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<TeamMember>> getUserTeams(
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                teamMemberService.getUserTeams(userId));
    }

    // REMOVE MEMBER FROM TEAM
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER', 'TEAM_LEAD')")
    public ResponseEntity<Void> removeMember(
            @PathVariable Long id) {

        teamMemberService.removeMember(id);

        return ResponseEntity.noContent().build();
    }
}
