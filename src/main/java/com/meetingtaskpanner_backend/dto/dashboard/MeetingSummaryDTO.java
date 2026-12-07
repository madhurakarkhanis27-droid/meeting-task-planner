package com.meetingtaskpanner_backend.dto.dashboard;

import java.time.LocalDate;

/**
 * Clean, consolidated Meeting Summary DTO.
 * Includes both individual meeting details and aggregate dashboard stats.
 */
public class MeetingSummaryDTO {
    // Individual Meeting Fields
    private Long id;
    private String title;
    private LocalDate date;
    private String time;
    private String department;
    private String status;
    private String organizedBy;
    private long taskCount;

    // Aggregate Summary Fields (Consolidated from V2)
    private long totalMeetings;
    private long activeTasks;
    private long overdueTasks;
    private long completedTasks;

    // Default Constructor
    public MeetingSummaryDTO() {
    }

    // Individual Meeting Constructor (Legacy/Analytics support)
    public MeetingSummaryDTO(Long id, String title, LocalDate date, String time, String department, String status, String organizedBy) {
        this.id = id;
        this.title = title;
        this.date = date;
        this.time = time;
        this.department = department;
        this.status = status;
        this.organizedBy = organizedBy;
    }

    public MeetingSummaryDTO(Long id, String title, LocalDate date, String time, String department, String status, String organizedBy, long taskCount) {
        this.id = id;
        this.title = title;
        this.date = date;
        this.time = time;
        this.department = department;
        this.status = status;
        this.organizedBy = organizedBy;
        this.taskCount = taskCount;
    }

    // Full Constructor
    public MeetingSummaryDTO(Long id, String title, LocalDate date, String time, String department, 
                             String status, String organizedBy, long totalMeetings, long activeTasks, 
                             long overdueTasks, long completedTasks) {
        this.id = id;
        this.title = title;
        this.date = date;
        this.time = time;
        this.department = department;
        this.status = status;
        this.organizedBy = organizedBy;
        this.totalMeetings = totalMeetings;
        this.activeTasks = activeTasks;
        this.overdueTasks = overdueTasks;
        this.completedTasks = completedTasks;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOrganizedBy() { return organizedBy; }
    public void setOrganizedBy(String organizedBy) { this.organizedBy = organizedBy; }

    public long getTotalMeetings() { return totalMeetings; }
    public void setTotalMeetings(long totalMeetings) { this.totalMeetings = totalMeetings; }

    public long getActiveTasks() { return activeTasks; }
    public void setActiveTasks(long activeTasks) { this.activeTasks = activeTasks; }

    public long getOverdueTasks() { return overdueTasks; }
    public void setOverdueTasks(long overdueTasks) { this.overdueTasks = overdueTasks; }

    public long getCompletedTasks() { return completedTasks; }
    public void setCompletedTasks(long completedTasks) { this.completedTasks = completedTasks; }

    public long getTaskCount() { return taskCount; }
    public void setTaskCount(long taskCount) { this.taskCount = taskCount; }
}
