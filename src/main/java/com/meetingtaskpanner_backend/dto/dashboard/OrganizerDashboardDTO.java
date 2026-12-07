package com.meetingtaskpanner_backend.dto.dashboard;

import java.util.List;

public class OrganizerDashboardDTO {
    private long totalMeetingsOrganized;
    private long myUpcomingMeetings;
    private long tasksAssignedPending;
    private long tasksAssignedCompleted;
    private long teamOverdueTasks;
    private double taskCompletionRate;
    private long pendingAttendanceCount;
    private List<MeetingSummaryDTO> myMeetingsDirectory;
    private List<EmployeeBottleneckDTO> taskBottlenecks;
    private List<EmployeePerformanceDTO> employeePerformance;
    private List<ActivityDTO> recentActivities;
    private List<DepartmentPerformanceDTO> departmentPerformance;
    private List<AttendanceTaskCorrelationDTO> attendanceCompletionCorrelation;
    private List<StatusCountDTO> taskStatusDistribution;
    private List<MonthlyCountDTO> meetingFrequency;
    private List<DepartmentFinancialYearTrendDTO> departmentFinancialYearTrend;
    private long totalTasksOrganized;
    private long ongoingMeetingsCount;
    private long completedMeetingsCount;
    private long cancelledMeetingsCount;

    public OrganizerDashboardDTO() {
    }

    public OrganizerDashboardDTO(long totalMeetingsOrganized, long myUpcomingMeetings, long tasksAssignedPending, long tasksAssignedCompleted, long teamOverdueTasks, double taskCompletionRate, long pendingAttendanceCount, List<MeetingSummaryDTO> myMeetingsDirectory, List<EmployeeBottleneckDTO> taskBottlenecks, List<EmployeePerformanceDTO> employeePerformance, List<ActivityDTO> recentActivities, List<DepartmentPerformanceDTO> departmentPerformance, List<AttendanceTaskCorrelationDTO> attendanceCompletionCorrelation, List<StatusCountDTO> taskStatusDistribution, List<MonthlyCountDTO> meetingFrequency, List<DepartmentFinancialYearTrendDTO> departmentFinancialYearTrend, long totalTasksOrganized, long ongoingMeetingsCount, long completedMeetingsCount, long cancelledMeetingsCount) {
        this.totalMeetingsOrganized = totalMeetingsOrganized;
        this.myUpcomingMeetings = myUpcomingMeetings;
        this.tasksAssignedPending = tasksAssignedPending;
        this.tasksAssignedCompleted = tasksAssignedCompleted;
        this.teamOverdueTasks = teamOverdueTasks;
        this.taskCompletionRate = taskCompletionRate;
        this.pendingAttendanceCount = pendingAttendanceCount;
        this.myMeetingsDirectory = myMeetingsDirectory;
        this.taskBottlenecks = taskBottlenecks;
        this.employeePerformance = employeePerformance;
        this.recentActivities = recentActivities;
        this.departmentPerformance = departmentPerformance;
        this.attendanceCompletionCorrelation = attendanceCompletionCorrelation;
        this.taskStatusDistribution = taskStatusDistribution;
        this.meetingFrequency = meetingFrequency;
        this.departmentFinancialYearTrend = departmentFinancialYearTrend;
        this.totalTasksOrganized = totalTasksOrganized;
        this.ongoingMeetingsCount = ongoingMeetingsCount;
        this.completedMeetingsCount = completedMeetingsCount;
        this.cancelledMeetingsCount = cancelledMeetingsCount;
    }

    // Getters and Setters...

    public List<StatusCountDTO> getTaskStatusDistribution() {
        return taskStatusDistribution;
    }

    public void setTaskStatusDistribution(List<StatusCountDTO> taskStatusDistribution) {
        this.taskStatusDistribution = taskStatusDistribution;
    }

    public List<MonthlyCountDTO> getMeetingFrequency() {
        return meetingFrequency;
    }

    public void setMeetingFrequency(List<MonthlyCountDTO> meetingFrequency) {
        this.meetingFrequency = meetingFrequency;
    }

    public List<DepartmentFinancialYearTrendDTO> getDepartmentFinancialYearTrend() {
        return departmentFinancialYearTrend;
    }

    public void setDepartmentFinancialYearTrend(List<DepartmentFinancialYearTrendDTO> departmentFinancialYearTrend) {
        this.departmentFinancialYearTrend = departmentFinancialYearTrend;
    }

    public long getTasksAssignedCompleted() {
        return tasksAssignedCompleted;
    }

    public void setTasksAssignedCompleted(long tasksAssignedCompleted) {
        this.tasksAssignedCompleted = tasksAssignedCompleted;
    }

    public long getTotalMeetingsOrganized() {
        return totalMeetingsOrganized;
    }

    public void setTotalMeetingsOrganized(long totalMeetingsOrganized) {
        this.totalMeetingsOrganized = totalMeetingsOrganized;
    }

    public long getMyUpcomingMeetings() {
        return myUpcomingMeetings;
    }

    public void setMyUpcomingMeetings(long myUpcomingMeetings) {
        this.myUpcomingMeetings = myUpcomingMeetings;
    }

    public long getTasksAssignedPending() {
        return tasksAssignedPending;
    }

    public void setTasksAssignedPending(long tasksAssignedPending) {
        this.tasksAssignedPending = tasksAssignedPending;
    }

    public long getTeamOverdueTasks() {
        return teamOverdueTasks;
    }

    public void setTeamOverdueTasks(long teamOverdueTasks) {
        this.teamOverdueTasks = teamOverdueTasks;
    }

    public double getTaskCompletionRate() {
        return taskCompletionRate;
    }

    public void setTaskCompletionRate(double taskCompletionRate) {
        this.taskCompletionRate = taskCompletionRate;
    }

    public long getPendingAttendanceCount() {
        return pendingAttendanceCount;
    }

    public void setPendingAttendanceCount(long pendingAttendanceCount) {
        this.pendingAttendanceCount = pendingAttendanceCount;
    }

    public List<MeetingSummaryDTO> getMyMeetingsDirectory() {
        return myMeetingsDirectory;
    }

    public void setMyMeetingsDirectory(List<MeetingSummaryDTO> myMeetingsDirectory) {
        this.myMeetingsDirectory = myMeetingsDirectory;
    }

    public List<EmployeeBottleneckDTO> getTaskBottlenecks() {
        return taskBottlenecks;
    }

    public void setTaskBottlenecks(List<EmployeeBottleneckDTO> taskBottlenecks) {
        this.taskBottlenecks = taskBottlenecks;
    }

    public List<EmployeePerformanceDTO> getEmployeePerformance() {
        return employeePerformance;
    }

    public void setEmployeePerformance(List<EmployeePerformanceDTO> employeePerformance) {
        this.employeePerformance = employeePerformance;
    }

    public List<ActivityDTO> getRecentActivities() {
        return recentActivities;
    }

    public void setRecentActivities(List<ActivityDTO> recentActivities) {
        this.recentActivities = recentActivities;
    }

    public List<DepartmentPerformanceDTO> getDepartmentPerformance() {
        return departmentPerformance;
    }

    public void setDepartmentPerformance(List<DepartmentPerformanceDTO> departmentPerformance) {
        this.departmentPerformance = departmentPerformance;
    }
    public List<AttendanceTaskCorrelationDTO> getAttendanceCompletionCorrelation() { return attendanceCompletionCorrelation; }
    public void setAttendanceCompletionCorrelation(List<AttendanceTaskCorrelationDTO> attendanceCompletionCorrelation) { this.attendanceCompletionCorrelation = attendanceCompletionCorrelation; }
    public long getTotalTasksOrganized() { return totalTasksOrganized; }
    public void setTotalTasksOrganized(long totalTasksOrganized) { this.totalTasksOrganized = totalTasksOrganized; }
    public long getOngoingMeetingsCount() { return ongoingMeetingsCount; }
    public void setOngoingMeetingsCount(long ongoingMeetingsCount) { this.ongoingMeetingsCount = ongoingMeetingsCount; }
    public long getCompletedMeetingsCount() { return completedMeetingsCount; }
    public void setCompletedMeetingsCount(long completedMeetingsCount) { this.completedMeetingsCount = completedMeetingsCount; }
    public long getCancelledMeetingsCount() { return cancelledMeetingsCount; }
    public void setCancelledMeetingsCount(long cancelledMeetingsCount) { this.cancelledMeetingsCount = cancelledMeetingsCount; }
}
