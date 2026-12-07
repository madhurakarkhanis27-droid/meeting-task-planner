
package com.meetingtaskpanner_backend.security;

import com.meetingtaskpanner_backend.entity.*;
import com.meetingtaskpanner_backend.repository.*;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service("meetingSecurityService")
public class MeetingSecurityService {

    private final MeetingRepository meetingRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;
    private final AttachmentRepository attachmentRepository;
    private final TaskRepository taskRepository;

    // Project-related repositories
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public MeetingSecurityService(
            MeetingRepository meetingRepository,
            UserRepository userRepository,
            EmployeeRepository employeeRepository,
            MeetingParticipantRepository meetingParticipantRepository,
            AttachmentRepository attachmentRepository,
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository) {

        this.meetingRepository = meetingRepository;
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.meetingParticipantRepository = meetingParticipantRepository;
        this.attachmentRepository = attachmentRepository;
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    // =========================================================
    // CURRENT USER
    // =========================================================

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email).orElse(null);
    }

    // =========================================================
    // MEETING ACCESS
    // =========================================================

    public boolean hasMeetingAccess(Long meetingId) {

        User user = getCurrentUser();

        if (user == null) {
            return false;
        }

        // Existing full-access roles
        if (user.getRole() == Role.ORGANIZER
                || user.getRole() == Role.COLLECTOR
                || user.getRole() == Role.ADMIN) {

            return true;
        }

        Optional<Meeting> meetingOpt =
                meetingRepository.findById(meetingId);

        if (meetingOpt.isEmpty()) {
            return true;
        }

        Meeting meeting = meetingOpt.get();

        // Check department access
        Optional<Employee> employeeOpt =
                employeeRepository.findByUserId(user.getId());

        String employeeDepartment =
                employeeOpt.map(Employee::getDepartmentName).orElse(null);

        String meetingDepartment = meeting.getDepartmentName();

        if (employeeDepartment != null
                && meetingDepartment != null
                && employeeDepartment.equalsIgnoreCase(meetingDepartment)) {

            return true;
        }

        // Check meeting participant access
        return meetingParticipantRepository.findByMeetingId(meetingId)
                .stream()
                .anyMatch(p ->
                        p.getUserId().equals(user.getId()));
    }

    // =========================================================
    // PROJECT ACCESS
    // =========================================================

    public boolean hasProjectAccess(Long projectId) {

        User user = getCurrentUser();

        if (user == null) {
            return false;
        }

        // Administrators and Collectors have full project access.
        if (user.getRole() == Role.ADMIN
                || user.getRole() == Role.COLLECTOR) {

            return true;
        }

        Optional<Project> projectOpt =
                projectRepository.findById(projectId);

        if (projectOpt.isEmpty()) {
            return true;
        }

        Project project = projectOpt.get();

        // Project manager access
        if (project.getManagerId() != null
                && project.getManagerId().equals(user.getId())) {

            return true;
        }

        // Project member access
        return projectMemberRepository
                .existsByProjectIdAndUserId(projectId, user.getId());
    }

    // =========================================================
    // ATTACHMENT ACCESS
    // =========================================================

    public boolean hasAttachmentAccess(Long attachmentId) {

        Optional<Attachment> attachmentOpt =
                attachmentRepository.findById(attachmentId);

        if (attachmentOpt.isEmpty()) {
            return true;
        }

        Attachment attachment = attachmentOpt.get();

        // Meeting attachment
        if (attachment.getMeetingId() != null) {

            return hasMeetingAccess(attachment.getMeetingId());
        }

        // Task attachment
        if (attachment.getTaskId() != null) {

            Optional<Task> taskOpt =
                    taskRepository.findById(attachment.getTaskId());

            if (taskOpt.isEmpty()) {
                return true;
            }

            Task task = taskOpt.get();

            // Meeting task attachment
            if (task.getMeetingId() != null) {

                return hasMeetingAccess(task.getMeetingId());
            }

            // Project task attachment
            if (task.getProjectId() != null) {

                return hasProjectAccess(task.getProjectId());
            }
        }

        return true;
    }
}
