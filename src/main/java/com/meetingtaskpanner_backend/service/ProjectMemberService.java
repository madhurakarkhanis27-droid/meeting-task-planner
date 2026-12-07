
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.entity.Project;
import com.meetingtaskpanner_backend.entity.ProjectMember;
import com.meetingtaskpanner_backend.entity.Role;
import com.meetingtaskpanner_backend.repository.ProjectMemberRepository;
import com.meetingtaskpanner_backend.repository.ProjectRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.util.SecurityUtils;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class ProjectMemberService {

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    public ProjectMemberService(
            ProjectMemberRepository projectMemberRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            SecurityUtils securityUtils) {

        this.projectMemberRepository = projectMemberRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    // ================= ADD MEMBER TO PROJECT =================

    public ProjectMember addMember(ProjectMember member) {

        if (member == null) {
            throw new IllegalArgumentException(
                    "Project member details are required");
        }

        if (member.getProjectId() == null) {
            throw new IllegalArgumentException(
                    "Project ID is required");
        }

        if (member.getUserId() == null) {
            throw new IllegalArgumentException(
                    "User ID is required");
        }

        Project project = projectRepository.findById(member.getProjectId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Project not found"));

        validateProjectManagementAccess(project);

        // Only active employees and team leads can be project members.
        boolean validEmployee =
                userRepository.findByIdAndRole(
                        member.getUserId(), Role.EMPLOYEE).isPresent();

        boolean validTeamLead =
                userRepository.findByIdAndRole(
                        member.getUserId(), Role.TEAM_LEAD).isPresent();

        if (!validEmployee && !validTeamLead) {
            throw new IllegalArgumentException(
                    "Only active employees and team leads can be added to projects");
        }

        if (projectMemberRepository.existsByProjectIdAndUserId(
                member.getProjectId(), member.getUserId())) {

            throw new IllegalArgumentException(
                    "User is already a member of this project");
        }

        // Do not accept client-supplied membership ID or join date.
        member.setId(null);
        member.setJoinedAt(LocalDateTime.now());

        if (member.getProjectRole() == null
                || member.getProjectRole().isBlank()) {

            member.setProjectRole("MEMBER");
        }

        return projectMemberRepository.save(member);
    }

    // ================= GET PROJECT MEMBERS =================

    @Transactional(readOnly = true)
    public List<ProjectMember> getProjectMembers(Long projectId) {

        if (projectId == null) {
            throw new IllegalArgumentException(
                    "Project ID is required");
        }

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Project not found"));

        validateProjectViewAccess(project);

        return projectMemberRepository.findByProjectId(projectId);
    }

    // ================= GET USER PROJECTS =================

    @Transactional(readOnly = true)
    public List<ProjectMember> getUserProjects(Long userId) {

        if (userId == null || !userRepository.existsById(userId)) {
            throw new IllegalArgumentException("User not found");
        }

        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null) {
            throw new AccessDeniedException(
                    "Authentication is required");
        }

        if (!isAdminOrOrganizer()
                && !Objects.equals(currentUserId, userId)) {

            throw new AccessDeniedException(
                    "You can only view your own project memberships");
        }

        return projectMemberRepository.findByUserId(userId);
    }

    // ================= REMOVE MEMBER FROM PROJECT =================

    public void removeMember(Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Project membership ID is required");
        }

        ProjectMember member = projectMemberRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Project membership not found"));

        Project project = projectRepository.findById(member.getProjectId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Project not found"));

        validateProjectManagementAccess(project);

        projectMemberRepository.delete(member);
    }

    // ================= PROJECT MANAGEMENT ACCESS =================

    private void validateProjectManagementAccess(Project project) {

        if (isAdminOrOrganizer()) {
            return;
        }

        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null) {
            throw new AccessDeniedException(
                    "Authentication is required");
        }

        if (securityUtils.isProjectManager()
                && Objects.equals(project.getManagerId(), currentUserId)) {
            return;
        }

        throw new AccessDeniedException(
                "You are not authorized to manage this project's members");
    }

    // ================= PROJECT VIEW ACCESS =================

    private void validateProjectViewAccess(Project project) {

        if (isAdminOrOrganizer()) {
            return;
        }

        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null) {
            throw new AccessDeniedException(
                    "Authentication is required");
        }

        // Project manager can view members.
        if (Objects.equals(project.getManagerId(), currentUserId)) {
            return;
        }

        // Direct project members, including team leads,
        // can view project members.
        boolean isMember =
                projectMemberRepository.existsByProjectIdAndUserId(
                        project.getId(), currentUserId);

        if (isMember) {
            return;
        }

        throw new AccessDeniedException(
                "You are not authorized to view this project's members");
    }

    // ================= ADMIN AND ORGANIZER CHECK =================

    private boolean isAdminOrOrganizer() {

        return securityUtils.isAdmin()
                || securityUtils.isOrganizer();
    }
}
