package com.meetingtaskpanner_backend.dto.dashboard;

public record StatusCountDTO(
    String status,
    long count,
    String color // Optional: color code for frontend
) {}
