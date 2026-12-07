
package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.entity.Team;
import com.meetingtaskpanner_backend.service.TeamService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
@CrossOrigin(origins = "*")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    // CREATE TEAM
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ResponseEntity<Team> createTeam(
            @RequestBody Team team) {

        Team createdTeam = teamService.createTeam(team);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createdTeam);
    }

    // GET ALL TEAMS
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Team>> getAllTeams() {

        return ResponseEntity.ok(
                teamService.getAllTeams());
    }

    // GET TEAM BY ID
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Team> getTeamById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                teamService.getTeamById(id));
    }

    // UPDATE TEAM
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER', 'TEAM_LEAD')")
    public ResponseEntity<Team> updateTeam(
            @PathVariable Long id,
            @RequestBody Team team) {

        return ResponseEntity.ok(
                teamService.updateTeam(id, team));
    }
}
