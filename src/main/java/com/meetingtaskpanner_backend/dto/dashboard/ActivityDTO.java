package com.meetingtaskpanner_backend.dto.dashboard;

import java.time.LocalDateTime;

public class ActivityDTO {
    private String user;
    private String action;
    private String target;
    private LocalDateTime timestamp;

    public ActivityDTO() {
    }

    public ActivityDTO(String user, String action, String target, LocalDateTime timestamp) {
        this.user = user;
        this.action = action;
        this.target = target;
        this.timestamp = timestamp;
    }

    public String getUser() {
        return user;
    }

    public void setUser(String user) {
        this.user = user;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
