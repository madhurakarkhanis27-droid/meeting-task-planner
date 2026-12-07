package com.meetingtaskpanner_backend.dto.dashboard;

public record DepartmentProductivityMatrixDTO(
    String department,
    long meetingsHeld,
    long tasksGenerated,
    long completedTasks,
    double completedTasksPerMeeting,
    double completionRate
) {}
