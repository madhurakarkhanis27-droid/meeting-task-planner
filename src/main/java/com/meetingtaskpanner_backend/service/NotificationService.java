
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.entity.Notification;
import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.repository.NotificationRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.util.PageMapper;
import com.meetingtaskpanner_backend.util.PaginationUtils;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    // ================= GET MY NOTIFICATIONS =================

    @Transactional(readOnly = true)
    public List<Notification> getMyNotifications() {

        Long userId = getCurrentUserId();

        return notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId);
    }

    // ================= GET PAGINATED NOTIFICATIONS =================

    @Transactional(readOnly = true)
    public PagedResponseDTO<Notification> getMyNotifications(
            int page, int size) {

        Long userId = getCurrentUserId();

        return PageMapper.toPagedResponse(
                notificationRepository
                        .findByUserIdOrderByCreatedAtDesc(
                                userId,
                                PaginationUtils.createPageable(
                                        page,
                                        size,
                                        "createdAt",
                                        Sort.Direction.DESC
                                )
                        )
        );
    }

    // ================= GET UNREAD COUNT =================

    @Transactional(readOnly = true)
    public long getUnreadCount() {

        Long userId = getCurrentUserId();

        return notificationRepository.countUnreadByUserId(userId);
    }

    // ================= MARK NOTIFICATION AS READ =================

    @Transactional
    public void markAsRead(Long notificationId) {

        if (notificationId == null) {
            throw new IllegalArgumentException(
                    "Notification ID is required");
        }

        Long currentUserId = getCurrentUserId();

        Notification notification = notificationRepository
                .findById(notificationId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Notification not found"));

        if (!Objects.equals(
                notification.getUserId(), currentUserId)) {

            throw new AccessDeniedException(
                    "You are not authorized to access this notification");
        }

        notification.setRead(true);

        notificationRepository.save(notification);
    }

    // ================= MARK ALL AS READ =================

    @Transactional
    public void markAllAsRead() {

        Long userId = getCurrentUserId();

        notificationRepository.markAllAsReadByUserId(userId);
    }

    // ================= CREATE NOTIFICATION =================

    @Transactional
    public void createNotification(
            Long userId,
            String title,
            String message,
            String type,
            Long resourceId) {

        if (userId == null || !userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                    "Notification recipient not found");
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Notification title is required");
        }

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Notification message is required");
        }

        Notification notification = new Notification(
                userId, title, message, type, resourceId);

        notificationRepository.save(notification);
    }

    // ================= MEETING SCHEDULED NOTIFICATION =================

    @Transactional
    public void notifyMeetingScheduled(
            Long meetingId,
            List<Long> attendeeIds,
            String title,
            LocalDate date,
            LocalTime time) {

        if (meetingId == null || date == null || time == null) {
            throw new IllegalArgumentException(
                    "Meeting details are required");
        }

        if (attendeeIds == null || attendeeIds.isEmpty()) {
            return;
        }

        String dateStr = date.format(
                DateTimeFormatter.ofPattern("dd MMM yyyy"));

        String timeStr = time.format(
                DateTimeFormatter.ofPattern("HH:mm"));

        String message = String.format(
                "Session scheduled for %s at %s. Participation requested.",
                dateStr, timeStr);

        String notificationTitle = "Meeting: "
                + (title == null ? "Untitled" : title);

        for (Long attendeeId : attendeeIds) {

            if (attendeeId != null) {
                createNotification(
                        attendeeId,
                        notificationTitle,
                        message,
                        "MEETING",
                        meetingId
                );
            }
        }
    }

    // ================= TASK ASSIGNED NOTIFICATION =================

    @Transactional
    public void notifyTaskAssigned(
            Long taskId,
            List<Long> assignedUserIds,
            String taskTitle,
            String meetingTitle) {

        if (taskId == null) {
            throw new IllegalArgumentException(
                    "Task ID is required");
        }

        if (assignedUserIds == null || assignedUserIds.isEmpty()) {
            return;
        }

        String message = String.format(
                "New Task Assigned: '%s' from Session '%s'. Action required.",
                taskTitle == null ? "Untitled" : taskTitle,
                meetingTitle == null ? "Untitled" : meetingTitle
        );

        for (Long userId : assignedUserIds) {

            if (userId != null) {
                createNotification(
                        userId,
                        "Task Assignment",
                        message,
                        "TASK",
                        taskId
                );
            }
        }
    }

    // ================= GET CURRENT USER =================

    private Long getCurrentUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getPrincipal().equals("anonymousUser")) {

            throw new AccessDeniedException(
                    "Authentication is required");
        }

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Authenticated user not found"));

        return user.getId();
    }
}
