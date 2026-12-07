
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.entity.Employee;
import com.meetingtaskpanner_backend.entity.EmployeeSkill;
import com.meetingtaskpanner_backend.repository.EmployeeRepository;
import com.meetingtaskpanner_backend.repository.EmployeeSkillRepository;
import com.meetingtaskpanner_backend.repository.SkillRepository;
import com.meetingtaskpanner_backend.util.SecurityUtils;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class EmployeeSkillService {

    private final EmployeeSkillRepository employeeSkillRepository;
    private final SkillRepository skillRepository;
    private final EmployeeRepository employeeRepository;
    private final SecurityUtils securityUtils;

    public EmployeeSkillService(
            EmployeeSkillRepository employeeSkillRepository,
            SkillRepository skillRepository,
            EmployeeRepository employeeRepository,
            SecurityUtils securityUtils) {

        this.employeeSkillRepository = employeeSkillRepository;
        this.skillRepository = skillRepository;
        this.employeeRepository = employeeRepository;
        this.securityUtils = securityUtils;
    }

    // Add skill to employee profile
    public EmployeeSkill addSkill(EmployeeSkill employeeSkill) {

        validateEmployeeSkill(employeeSkill);

        Employee employee = employeeRepository.findById(employeeSkill.getEmployeeId())
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));

        validateEmployeeSkillManagementAccess(employee);

        if (!skillRepository.existsById(employeeSkill.getSkillId())) {
            throw new IllegalArgumentException("Skill not found");
        }

        if (employeeSkillRepository.existsByEmployeeIdAndSkillId(
                employeeSkill.getEmployeeId(),
                employeeSkill.getSkillId())) {

            throw new IllegalArgumentException(
                    "Employee already has this skill");
        }

        return employeeSkillRepository.save(employeeSkill);
    }

    // Get all skills of an employee
    @Transactional(readOnly = true)
    public List<EmployeeSkill> getEmployeeSkills(Long employeeId) {

        if (employeeId == null) {
            throw new IllegalArgumentException(
                    "Employee ID is required");
        }

        return employeeSkillRepository.findByEmployeeId(employeeId);
    }

    // Get employees having a particular skill
    @Transactional(readOnly = true)
    public List<EmployeeSkill> getEmployeesBySkill(Long skillId) {

        if (skillId == null || !skillRepository.existsById(skillId)) {
            throw new IllegalArgumentException("Skill not found");
        }

        return employeeSkillRepository.findBySkillId(skillId);
    }

    // Update employee skill
    public EmployeeSkill updateSkill(
            Long id, EmployeeSkill updatedSkill) {

        validateEmployeeSkill(updatedSkill);

        EmployeeSkill existingSkill =
                employeeSkillRepository.findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Employee skill not found"));

        Employee employee = employeeRepository.findById(existingSkill.getEmployeeId())
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));

        validateEmployeeSkillManagementAccess(employee);

        if (!existingSkill.getEmployeeId().equals(
                updatedSkill.getEmployeeId()) ||
                !existingSkill.getSkillId().equals(
                        updatedSkill.getSkillId())) {

            throw new IllegalArgumentException(
                    "Employee ID and Skill ID cannot be changed");
        }

        existingSkill.setProficiencyLevel(
                updatedSkill.getProficiencyLevel());

        existingSkill.setYearsOfExperience(
                updatedSkill.getYearsOfExperience());

        return employeeSkillRepository.save(existingSkill);
    }

    // Remove skill from employee profile
    public void removeSkill(Long id) {

        EmployeeSkill employeeSkill =
                employeeSkillRepository.findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Employee skill not found"));

        Employee employee = employeeRepository.findById(employeeSkill.getEmployeeId())
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));

        validateEmployeeSkillManagementAccess(employee);

        employeeSkillRepository.delete(employeeSkill);
    }

    private void validateEmployeeSkillManagementAccess(Employee employee) {
        if (securityUtils.isPrivilegedUser()) {
            return;
        }

        Long currentUserId = securityUtils.getCurrentUserId();
        if (!Objects.equals(employee.getUserId(), currentUserId)) {
            throw new AccessDeniedException("You are not authorized to manage this employee's skills");
        }
    }

    // Validate employee skill details
    private void validateEmployeeSkill(EmployeeSkill employeeSkill) {

        if (employeeSkill == null ||
                employeeSkill.getEmployeeId() == null ||
                employeeSkill.getSkillId() == null) {

            throw new IllegalArgumentException(
                    "Employee ID and Skill ID are required");
        }

        if (employeeSkill.getProficiencyLevel() == null ||
                employeeSkill.getProficiencyLevel().isBlank()) {

            throw new IllegalArgumentException(
                    "Proficiency level is required");
        }

        BigDecimal experience =
                employeeSkill.getYearsOfExperience();

        if (experience == null ||
                experience.compareTo(BigDecimal.ZERO) < 0 ||
                experience.compareTo(new BigDecimal("99.9")) > 0) {

            throw new IllegalArgumentException(
                    "Years of experience must be between 0 and 99.9");
        }

        if (!List.of(
                "BEGINNER",
                "INTERMEDIATE",
                "ADVANCED",
                "EXPERT"
        ).contains(employeeSkill.getProficiencyLevel().toUpperCase())) {

            throw new IllegalArgumentException(
                    "Invalid proficiency level");
        }

        employeeSkill.setProficiencyLevel(
                employeeSkill.getProficiencyLevel().toUpperCase());
    }
}
