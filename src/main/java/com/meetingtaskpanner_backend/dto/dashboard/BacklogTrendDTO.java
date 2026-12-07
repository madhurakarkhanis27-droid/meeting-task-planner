package com.meetingtaskpanner_backend.dto.dashboard;

public record BacklogTrendDTO(
    String period,
    long meetingCount,
    long pendingTasks
) {}
