package com.meetingtaskpanner_backend.dto.dashboard;

public record AttendanceTaskCorrelationDTO(
    Long meetingId,
    String meetingTitle,
    String department,
    double attendanceRate,
    double taskCompletionRate,
    long participantCount,
    long presentCount,
    long totalTasks,
    long completedTasks
) {}
