
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.entity.Skill;
import com.meetingtaskpanner_backend.repository.SkillRepository;
import com.meetingtaskpanner_backend.util.SecurityUtils;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SkillService {

    private final SkillRepository skillRepository;
    private final SecurityUtils securityUtils;

    public SkillService(SkillRepository skillRepository, SecurityUtils securityUtils) {
        this.skillRepository = skillRepository;
        this.securityUtils = securityUtils;
    }

    // Create skill
    public Skill createSkill(Skill skill) {

        if (!securityUtils.isPrivilegedUser() && !securityUtils.isHOD()) {
            throw new AccessDeniedException("You are not authorized to create skills");
        }

        validateSkill(skill);

        if (skillRepository.existsByName(skill.getName().trim())) {
            throw new IllegalArgumentException(
                    "Skill already exists");
        }

        skill.setName(skill.getName().trim());

        return skillRepository.save(skill);
    }

    // Get all skills
    @Transactional(readOnly = true)
    public List<Skill> getAllSkills() {
        return skillRepository.findAll();
    }

    // Get skill by ID
    @Transactional(readOnly = true)
    public Skill getSkillById(Long id) {

        return skillRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Skill not found with ID: " + id));
    }

    // Update skill
    public Skill updateSkill(Long id, Skill updatedSkill) {

        if (!securityUtils.isPrivilegedUser() && !securityUtils.isHOD()) {
            throw new AccessDeniedException("You are not authorized to update skills");
        }

        validateSkill(updatedSkill);

        Skill existingSkill = getSkillById(id);
        String newName = updatedSkill.getName().trim();

        if (!existingSkill.getName().equalsIgnoreCase(newName)
                && skillRepository.existsByName(newName)) {

            throw new IllegalArgumentException(
                    "Skill name already exists");
        }

        existingSkill.setName(newName);
        existingSkill.setDescription(
                updatedSkill.getDescription());

        return skillRepository.save(existingSkill);
    }

    // Validate skill
    private void validateSkill(Skill skill) {

        if (skill == null || skill.getName() == null
                || skill.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "Skill name is required");
        }
    }
}
