package com.meetingtaskpanner_backend.dto.dashboard;

public record DepartmentFinancialYearTrendDTO(
    String department,
    String financialYear,
    long meetingsHeld,
    long tasksCreated,
    double averageProgress
) {}
