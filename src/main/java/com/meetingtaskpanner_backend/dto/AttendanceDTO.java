package com.meetingtaskpanner_backend.dto;

public class AttendanceDTO {
    private Long userId;
    private String userName;
    private String department;
    private String status; // PRESENT, ABSENT, UNMARKED
    private String arrivalTime;

    public AttendanceDTO() {
    }

    public AttendanceDTO(Long userId, String userName, String department, String status, String arrivalTime) {
        this.userId = userId;
        this.userName = userName;
        this.department = department;
        this.status = status;
        this.arrivalTime = arrivalTime;
    }

    // Getters and Setters
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(String arrivalTime) { this.arrivalTime = arrivalTime; }
}
