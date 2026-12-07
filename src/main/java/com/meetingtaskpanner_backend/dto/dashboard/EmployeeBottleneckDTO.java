package com.meetingtaskpanner_backend.dto.dashboard;

public class EmployeeBottleneckDTO {
    private String employeeName;
    private String avatarInitials;
    private long overdueCount;
    private String oldestOverdueTaskDate;
    private long daysOverdue;

    public EmployeeBottleneckDTO() {
    }

    public EmployeeBottleneckDTO(String employeeName, String avatarInitials, long overdueCount) {
        this.employeeName = employeeName;
        this.avatarInitials = avatarInitials;
        this.overdueCount = overdueCount;
    }

    public EmployeeBottleneckDTO(String employeeName, String avatarInitials, long overdueCount, String oldestOverdueTaskDate, long daysOverdue) {
        this.employeeName = employeeName;
        this.avatarInitials = avatarInitials;
        this.overdueCount = overdueCount;
        this.oldestOverdueTaskDate = oldestOverdueTaskDate;
        this.daysOverdue = daysOverdue;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public String getAvatarInitials() {
        return avatarInitials;
    }

    public void setAvatarInitials(String avatarInitials) {
        this.avatarInitials = avatarInitials;
    }

    public long getOverdueCount() {
        return overdueCount;
    }

    public void setOverdueCount(long overdueCount) {
        this.overdueCount = overdueCount;
    }

    public String getOldestOverdueTaskDate() {
        return oldestOverdueTaskDate;
    }

    public void setOldestOverdueTaskDate(String oldestOverdueTaskDate) {
        this.oldestOverdueTaskDate = oldestOverdueTaskDate;
    }

    public long getDaysOverdue() {
        return daysOverdue;
    }

    public void setDaysOverdue(long daysOverdue) {
        this.daysOverdue = daysOverdue;
    }
}
