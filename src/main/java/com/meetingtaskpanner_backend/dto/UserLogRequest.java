package com.meetingtaskpanner_backend.dto;

public class UserLogRequest {
    private Long userId;
    private String action;
    private String details;

    public UserLogRequest() {}

    public UserLogRequest(Long userId, String action, String details) {
        this.userId = userId;
        this.action = action;
        this.details = details;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }
}
