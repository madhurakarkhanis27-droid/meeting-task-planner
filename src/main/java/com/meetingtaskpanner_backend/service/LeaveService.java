
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.entity.EmployeeLeave;
import com.meetingtaskpanner_backend.entity.Project;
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
import java.util.stream.Collectors;

@Service
@Transactional
public class LeaveService {

    private final EmployeeLeaveRepository leaveRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SecurityUtils securityUtils;

    public LeaveService(
            EmployeeLeaveRepository leaveRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            SecurityUtils securityUtils) {

        this.leaveRepository = leaveRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.securityUtils = securityUtils;
    }

    // Employee applies for leave.
    public EmployeeLeave applyLeave(EmployeeLeave leave) {

        Long userId = getCurrentUserId();

        if (leave.getStartDate() == null || leave.getEndDate() == null) {
            throw new IllegalArgumentException("Leave dates are required");
        }

        if (leave.getStartDate().isAfter(leave.getEndDate())) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date");
        }

        if (leave.getStartDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Leave cannot start in the past");
        }

        if (leave.getLeaveType() == null || leave.getLeaveType().isBlank()) {
            throw new IllegalArgumentException("Leave type is required");
        }

        List<EmployeeLeave> overlapping =
                leaveRepository
                .findByUserIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        userId,
                        leave.getEndDate(),
                        leave.getStartDate());

        boolean hasExistingLeave = overlapping.stream()
                .anyMatch(existing ->
                        !"REJECTED".equalsIgnoreCase(existing.getStatus()));

        if (hasExistingLeave) {
            throw new IllegalArgumentException(
                    "You already have a leave request overlapping these dates");
        }

        // Never accept employee ID, approval status or approver from request.
        leave.setId(null);
        leave.setUserId(userId);
        leave.setStatus("PENDING");
        leave.setApprovedBy(null);

        return leaveRepository.save(leave);
    }

    // Employee views their own leave requests.
    @Transactional(readOnly = true)
    public List<EmployeeLeave> getMyLeaves() {
        return leaveRepository.findByUserId(getCurrentUserId());
    }

    // Project Manager views leave requests of their project members.
    @Transactional(readOnly = true)
    public List<EmployeeLeave> getAllLeaves() {

        Long managerId = validateProjectManager();

        return leaveRepository.findAll().stream()
                .filter(leave -> hasManagedProjectMembership(
                        managerId, leave.getUserId()))
                .collect(Collectors.toList());
    }

    // Project Manager views pending requests of their project members.
    @Transactional(readOnly = true)
    public List<EmployeeLeave> getPendingLeaves() {

        Long managerId = validateProjectManager();

        return leaveRepository.findByStatus("PENDING").stream()
                .filter(leave -> hasManagedProjectMembership(
                        managerId, leave.getUserId()))
                .collect(Collectors.toList());
    }

    // Only the Project Manager responsible for the employee's project
    // can approve a leave request.
    public EmployeeLeave approveLeave(Long leaveId) {

        EmployeeLeave leave = findLeave(leaveId);

        validateEmployeeProjectAccess(leave.getUserId());

        if (!"PENDING".equalsIgnoreCase(leave.getStatus())) {
            throw new IllegalArgumentException(
                    "Only pending leave requests can be approved");
        }

        leave.setStatus("APPROVED");
        leave.setApprovedBy(getCurrentUserId());

        return leaveRepository.save(leave);
    }

    // Only the Project Manager responsible for the employee's project
    // can reject a leave request.
    public EmployeeLeave rejectLeave(Long leaveId) {

        EmployeeLeave leave = findLeave(leaveId);

        validateEmployeeProjectAccess(leave.getUserId());

        if (!"PENDING".equalsIgnoreCase(leave.getStatus())) {
            throw new IllegalArgumentException(
                    "Only pending leave requests can be rejected");
        }

        leave.setStatus("REJECTED");
        leave.setApprovedBy(getCurrentUserId());

        return leaveRepository.save(leave);
    }

    private EmployeeLeave findLeave(Long leaveId) {

        if (leaveId == null) {
            throw new IllegalArgumentException("Leave ID is required");
        }

        return leaveRepository.findById(leaveId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Leave request not found"));
    }

    private Long getCurrentUserId() {

        Long userId = securityUtils.getCurrentUserId();

        if (userId == null) {
            throw new AccessDeniedException(
                    "You must be logged in to perform this action");
        }

        return userId;
    }

    private Long validateProjectManager() {

        Long managerId = getCurrentUserId();

        if (!securityUtils.isProjectManager()) {
            throw new AccessDeniedException(
                    "Only Project Managers can view employee leave requests");
        }

        return managerId;
    }

    private void validateEmployeeProjectAccess(Long employeeId) {

        Long managerId = validateProjectManager();

        if (!hasManagedProjectMembership(managerId, employeeId)) {
            throw new AccessDeniedException(
                    "You can only manage leave requests of employees in your projects");
        }
    }

    private boolean hasManagedProjectMembership(
            Long managerId, Long employeeId) {

        if (employeeId == null) {
            return false;
        }

        List<Project> managedProjects = projectRepository.findAll().stream()
                .filter(project ->
                        Objects.equals(project.getManagerId(), managerId))
                .collect(Collectors.toList());

        return managedProjects.stream().anyMatch(project ->
                projectMemberRepository.existsByProjectIdAndUserId(
                        project.getId(), employeeId));
    }
}
