package com.meetingtaskpanner_backend.dto.dashboard;

import java.time.LocalDate;

public class TaskSummaryDTO {
    private Long id;
    private String description;
    private LocalDate deadline;
    private String meetingTitle;
    private String assignedBy;
    private String status;

    public TaskSummaryDTO() {
    }

    public TaskSummaryDTO(Long id, String description, LocalDate deadline, String meetingTitle) {
        this.id = id;
        this.description = description;
        this.deadline = deadline;
        this.meetingTitle = meetingTitle;
    }

    public TaskSummaryDTO(Long id, String description, LocalDate deadline, String meetingTitle, String assignedBy) {
        this.id = id;
        this.description = description;
        this.deadline = deadline;
        this.meetingTitle = meetingTitle;
        this.assignedBy = assignedBy;
    }

    public TaskSummaryDTO(Long id, String description, LocalDate deadline, String meetingTitle, String assignedBy, String status) {
        this.id = id;
        this.description = description;
        this.deadline = deadline;
        this.meetingTitle = meetingTitle;
        this.assignedBy = assignedBy;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public String getMeetingTitle() {
        return meetingTitle;
    }

    public void setMeetingTitle(String meetingTitle) {
        this.meetingTitle = meetingTitle;
    }

    public String getAssignedBy() {
        return assignedBy;
    }

    public void setAssignedBy(String assignedBy) {
        this.assignedBy = assignedBy;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
