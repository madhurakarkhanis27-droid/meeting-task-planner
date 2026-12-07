
package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.entity.EmployeeSkill;
import com.meetingtaskpanner_backend.service.EmployeeSkillService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employee-skills")
@CrossOrigin(origins = "*")
public class EmployeeSkillController {

    private final EmployeeSkillService employeeSkillService;

    public EmployeeSkillController(
            EmployeeSkillService employeeSkillService) {
        this.employeeSkillService = employeeSkillService;
    }

    // Add skill to employee
    @PostMapping
    public ResponseEntity<EmployeeSkill> addSkill(
            @RequestBody EmployeeSkill employeeSkill) {

        EmployeeSkill savedSkill =
                employeeSkillService.addSkill(employeeSkill);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(savedSkill);
    }

    // Get all skills of an employee
    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<EmployeeSkill>> getEmployeeSkills(
            @PathVariable Long employeeId) {

        return ResponseEntity.ok(
                employeeSkillService.getEmployeeSkills(employeeId));
    }

    // Get employees having a particular skill
    @GetMapping("/skill/{skillId}")
    public ResponseEntity<List<EmployeeSkill>> getEmployeesBySkill(
            @PathVariable Long skillId) {

        return ResponseEntity.ok(
                employeeSkillService.getEmployeesBySkill(skillId));
    }

    // Update employee skill
    @PutMapping("/{id}")
    public ResponseEntity<EmployeeSkill> updateSkill(
            @PathVariable Long id,
            @RequestBody EmployeeSkill employeeSkill) {

        return ResponseEntity.ok(
                employeeSkillService.updateSkill(id, employeeSkill));
    }

    // Remove skill from employee
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeSkill(
            @PathVariable Long id) {

        employeeSkillService.removeSkill(id);

        return ResponseEntity.noContent().build();
    }
}
