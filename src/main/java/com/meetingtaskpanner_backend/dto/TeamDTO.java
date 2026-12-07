package com.meetingtaskpanner_backend.dto;

import java.time.LocalDateTime;

public class TeamDTO {
    private Long id;
    private String name;
    private String description;
    private Long teamLeadUserId;
    private String teamLeadUserName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public TeamDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getTeamLeadUserId() { return teamLeadUserId; }
    public void setTeamLeadUserId(Long teamLeadUserId) { this.teamLeadUserId = teamLeadUserId; }

    public String getTeamLeadUserName() { return teamLeadUserName; }
    public void setTeamLeadUserName(String teamLeadUserName) { this.teamLeadUserName = teamLeadUserName; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
