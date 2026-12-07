package com.meetingtaskpanner_backend.dto;

public class MeetingNoteDTO {
    private Long id;
    private String title;
    private String content;
    private String department;
    private Long taskId;
    private String createdAt;
    private String createdBy;

    public MeetingNoteDTO() {
    }

    public MeetingNoteDTO(Long id, String title, String content, String department, Long taskId, String createdAt, String createdBy) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.department = department;
        this.taskId = taskId;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}
