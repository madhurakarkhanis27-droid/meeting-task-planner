package com.meetingtaskpanner_backend.dto.dashboard;

public record DepartmentTaskRatioDTO(
    String department,
    long meetingsHeld,
    long tasksGenerated,
    double averageTasksPerMeeting
) {}
