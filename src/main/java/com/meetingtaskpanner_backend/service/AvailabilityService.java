
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.entity.EmployeeAvailability;
import com.meetingtaskpanner_backend.entity.EmployeeLeave;
import com.meetingtaskpanner_backend.entity.Project;
import com.meetingtaskpanner_backend.repository.EmployeeAvailabilityRepository;
import com.meetingtaskpanner_backend.repository.EmployeeLeaveRepository;
import com.meetingtaskpanner_backend.repository.ProjectMemberRepository;
import com.meetingtaskpanner_backend.repository.ProjectRepository;
import com.meetingtaskpanner_backend.util.SecurityUtils;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class AvailabilityService {

    private final EmployeeAvailabilityRepository availabilityRepository;
    private final EmployeeLeaveRepository leaveRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SecurityUtils securityUtils;

    public AvailabilityService(
            EmployeeAvailabilityRepository availabilityRepository,
            EmployeeLeaveRepository leaveRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            SecurityUtils securityUtils) {

        this.availabilityRepository = availabilityRepository;
        this.leaveRepository = leaveRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.securityUtils = securityUtils;
    }

    // Employee sets their own availability.
    public EmployeeAvailability setAvailability(
            EmployeeAvailability availability) {

        Long userId = getCurrentUserId();

        if (availability == null
                || availability.getAvailabilityDate() == null) {
            throw new IllegalArgumentException(
                    "Availability date is required");
        }

        if (availability.getAvailabilityDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Past availability cannot be changed");
        }

        LocalDate date = availability.getAvailabilityDate();

        if (isOnApprovedLeave(userId, date)) {
            throw new IllegalArgumentException(
                    "You cannot mark yourself available during approved leave");
        }

        EmployeeAvailability existing = availabilityRepository
                .findByUserIdAndAvailabilityDate(userId, date)
                .orElse(null);

        if (existing != null) {
            existing.setAvailable(availability.isAvailable());
            existing.setReason(availability.getReason());
            return availabilityRepository.save(existing);
        }

        availability.setId(null);
        availability.setUserId(userId);

        return availabilityRepository.save(availability);
    }

    // Employee views their own availability.
    @Transactional(readOnly = true)
    public List<EmployeeAvailability> getMyAvailability() {
        return availabilityRepository.findByUserId(getCurrentUserId());
    }

    // Only a Project Manager can view availability of their project members.
    @Transactional(readOnly = true)
    public List<EmployeeAvailability> getEmployeeAvailability(Long userId) {

        validateProjectManagerAccess(userId);

        return availabilityRepository.findByUserId(userId);
    }

    // Used by the controller for a secure availability check.
    // Employees can check themselves; Project Managers can check
    // employees who belong to their managed projects.
    @Transactional(readOnly = true)
    public boolean checkEmployeeAvailability(Long userId, LocalDate date) {

        Long currentUserId = getCurrentUserId();

        if (userId == null || date == null) {
            throw new IllegalArgumentException(
                    "User ID and date are required");
        }

        if (!Objects.equals(currentUserId, userId)) {
            validateProjectManagerAccess(userId);
        }

        return isEmployeeAvailable(userId, date);
    }

    // Internal availability check used by task assignment.
    // Do not add user-facing authorization here because the task
    // assignment service also calls this method.
    @Transactional(readOnly = true)
    boolean isEmployeeAvailable(Long userId, LocalDate date) {

        if (userId == null || date == null) {
            throw new IllegalArgumentException(
                    "User ID and date are required");
        }

        if (isOnApprovedLeave(userId, date)) {
            return false;
        }

        EmployeeAvailability availability = availabilityRepository
                .findByUserIdAndAvailabilityDate(userId, date)
                .orElse(null);

        // If no availability record exists, assume available.
        return availability == null || availability.isAvailable();
    }

    private boolean isOnApprovedLeave(Long userId, LocalDate date) {

        List<EmployeeLeave> leaves = leaveRepository
                .findByUserIdAndStatus(userId, "APPROVED");

        return leaves.stream().anyMatch(leave ->
                !date.isBefore(leave.getStartDate())
                && !date.isAfter(leave.getEndDate()));
    }

    private void validateProjectManagerAccess(Long employeeId) {

        Long managerId = getCurrentUserId();

        if (!securityUtils.isProjectManager()) {
            throw new AccessDeniedException(
                    "Only Project Managers can view other employees' availability");
        }

        if (employeeId == null || !hasManagedProjectMembership(
                managerId, employeeId)) {
            throw new AccessDeniedException(
                    "You can only view availability of employees in your projects");
        }
    }

    private boolean hasManagedProjectMembership(
            Long managerId, Long employeeId) {

        return projectRepository.findAll().stream()
                .filter(project ->
                        Objects.equals(project.getManagerId(), managerId))
                .anyMatch(project ->
                        projectMemberRepository.existsByProjectIdAndUserId(
                                project.getId(), employeeId));
    }

    private Long getCurrentUserId() {

        Long userId = securityUtils.getCurrentUserId();

        if (userId == null) {
            throw new AccessDeniedException(
                    "You must be logged in");
        }

        return userId;
    }
}
