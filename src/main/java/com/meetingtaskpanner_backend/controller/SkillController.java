
package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.entity.Skill;
import com.meetingtaskpanner_backend.service.SkillService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/skills")
@CrossOrigin(origins = "*")
public class SkillController {

    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    // Create skill
    @PostMapping
    public ResponseEntity<Skill> createSkill(
            @RequestBody Skill skill) {

        Skill createdSkill = skillService.createSkill(skill);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createdSkill);
    }

    // Get all skills
    @GetMapping
    public ResponseEntity<List<Skill>> getAllSkills() {
        return ResponseEntity.ok(skillService.getAllSkills());
    }

    // Get skill by ID
    @GetMapping("/{id}")
    public ResponseEntity<Skill> getSkillById(
            @PathVariable Long id) {

        return ResponseEntity.ok(skillService.getSkillById(id));
    }

    // Update skill
    @PutMapping("/{id}")
    public ResponseEntity<Skill> updateSkill(
            @PathVariable Long id,
            @RequestBody Skill skill) {

        return ResponseEntity.ok(
                skillService.updateSkill(id, skill));
    }
}
