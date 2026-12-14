
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.entity.Project;
import com.meetingtaskpanner_backend.entity.Role;

import com.meetingtaskpanner_backend.repository.ProjectRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;

import com.meetingtaskpanner_backend.util.SecurityUtils;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    public ProjectService(
            ProjectRepository projectRepository,
            UserRepository userRepository,
            SecurityUtils securityUtils) {

        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    // ================= CREATE PROJECT =================

    public Project createProject(Project project) {

        if (!securityUtils.isAdmin()
                && !securityUtils.isOrganizer()
                && !securityUtils.isHOD()) {

            throw new AccessDeniedException(
                    "You are not authorized to create projects");
        }

        validateProject(project);
        validateProjectManager(project.getManagerId());

        return projectRepository.save(project);
    }

    // ================= GET ALL PROJECTS =================

    @Transactional(readOnly = true)
    public List<Project> getAllProjects() {
        requireAuthenticatedProjectRead();
        return projectRepository.findAll();
    }

    // ================= GET PROJECT BY ID =================

    @Transactional(readOnly = true)
    public Project getProjectById(Long id) {

        requireAuthenticatedProjectRead();

        if (id == null) {
            throw new IllegalArgumentException(
                    "Project ID is required");
        }

        Project project = projectRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Project not found with ID: " + id));

        return project;
    }

    // ================= UPDATE PROJECT =================

    public Project updateProject(
            Long id,
            Project updatedProject) {

        Project existingProject = getProjectById(id);

        Long currentUserId = securityUtils.getCurrentUserId();

        boolean isAdminOrOrganizer =
                securityUtils.isAdmin()
                        || securityUtils.isOrganizer();

        boolean isProjectManager =
                securityUtils.isProjectManager()
                        && Objects.equals(
                                existingProject.getManagerId(),
                                currentUserId);

        if (!isAdminOrOrganizer && !isProjectManager) {

            throw new AccessDeniedException(
                    "You are not authorized to update this project");
        }

        validateProject(updatedProject);

        // Only ADMIN or ORGANIZER can change the assigned manager.
        if (!isAdminOrOrganizer
                && !Objects.equals(
                        existingProject.getManagerId(),
                        updatedProject.getManagerId())) {

            throw new AccessDeniedException(
                    "Only ADMIN or ORGANIZER can change the project manager");
        }

        validateProjectManager(updatedProject.getManagerId());

        existingProject.setName(updatedProject.getName());
        existingProject.setDescription(updatedProject.getDescription());
        existingProject.setManagerId(updatedProject.getManagerId());
        existingProject.setStartDate(updatedProject.getStartDate());
        existingProject.setEndDate(updatedProject.getEndDate());
        existingProject.setStatus(updatedProject.getStatus());
        existingProject.setPriority(updatedProject.getPriority());

        return projectRepository.save(existingProject);
    }

    // ================= PROJECT READ AUTHENTICATION =================

    private void requireAuthenticatedProjectRead() {
        if (securityUtils.getCurrentUserId() == null) {
            throw new AccessDeniedException(
                    "Authentication is required");
        }
    }

    // ================= VALIDATE PROJECT MANAGER =================

    private void validateProjectManager(Long managerId) {

        if (managerId == null
                || userRepository.findByIdAndRole(
                        managerId,
                        Role.PROJECT_MANAGER).isEmpty()) {

            throw new IllegalArgumentException(
                    "Selected user does not exist or is not an active PROJECT_MANAGER");
        }
    }

    // ================= VALIDATE PROJECT DETAILS =================

    private void validateProject(Project project) {

        if (project == null) {
            throw new IllegalArgumentException(
                    "Project details are required");
        }

        if (project.getName() == null
                || project.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "Project name is required");
        }

        if (project.getManagerId() == null) {
            throw new IllegalArgumentException(
                    "Project manager is required");
        }

        if (project.getStartDate() == null) {
            throw new IllegalArgumentException(
                    "Project start date is required");
        }

        if (project.getEndDate() != null
                && project.getEndDate().isBefore(
                        project.getStartDate())) {

            throw new IllegalArgumentException(
                    "Project end date cannot be before project start date");
        }
    }
}
