package com.meetingtaskpanner_backend.dto.dashboard;

public record MeetingTypeImpactDTO(
    String meetingType,
    long meetingsHeld,
    long tasksGenerated,
    long completedTasks,
    long pendingTasks
) {}
