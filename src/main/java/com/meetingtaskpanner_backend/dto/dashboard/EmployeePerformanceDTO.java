package com.meetingtaskpanner_backend.dto.dashboard;

public class EmployeePerformanceDTO {
    private String employeeName;
    private long totalTasks;
    private long completedTasks;
    private long overdueTasks;
    private long attendanceMeetings;
    private long presentMeetings;
    private double attendanceRate;
    private double completionRate;

    public EmployeePerformanceDTO() {
    }

    public EmployeePerformanceDTO(String employeeName, long totalTasks, long completedTasks, long overdueTasks,
                                  long attendanceMeetings, long presentMeetings, double attendanceRate, double completionRate) {
        this.employeeName = employeeName;
        this.totalTasks = totalTasks;
        this.completedTasks = completedTasks;
        this.overdueTasks = overdueTasks;
        this.attendanceMeetings = attendanceMeetings;
        this.presentMeetings = presentMeetings;
        this.attendanceRate = attendanceRate;
        this.completionRate = completionRate;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public long getTotalTasks() {
        return totalTasks;
    }

    public void setTotalTasks(long totalTasks) {
        this.totalTasks = totalTasks;
    }

    public long getCompletedTasks() {
        return completedTasks;
    }

    public void setCompletedTasks(long completedTasks) {
        this.completedTasks = completedTasks;
    }

    public long getOverdueTasks() {
        return overdueTasks;
    }

    public void setOverdueTasks(long overdueTasks) {
        this.overdueTasks = overdueTasks;
    }

    public long getAttendanceMeetings() {
        return attendanceMeetings;
    }

    public void setAttendanceMeetings(long attendanceMeetings) {
        this.attendanceMeetings = attendanceMeetings;
    }

    public long getPresentMeetings() {
        return presentMeetings;
    }

    public void setPresentMeetings(long presentMeetings) {
        this.presentMeetings = presentMeetings;
    }

    public double getAttendanceRate() {
        return attendanceRate;
    }

    public void setAttendanceRate(double attendanceRate) {
        this.attendanceRate = attendanceRate;
    }

    public double getCompletionRate() {
        return completionRate;
    }

    public void setCompletionRate(double completionRate) {
        this.completionRate = completionRate;
    }
}
