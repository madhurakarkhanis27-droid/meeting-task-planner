package com.meetingtaskpanner_backend.dto.dashboard;

import java.util.List;

public class CollectorDashboardDTO {
    private long totalMeetings;
    private long totalMeetingsThisMonth;
    private long totalTasks;
    private long completedTasks;
    private long activeTasks;
    private long inProgressTasks;
    private long plannedMeetingsCount;
    private long ongoingMeetingsCount;
    private long completedMeetingsCount;
    private long cancelledMeetingsCount;
    private double overallCompletionRate;
    private long criticalOverdueTasks;
    private List<DepartmentPerformanceDTO> departmentPerformance;
    private List<EmployeePerformanceDTO> employeePerformance;
    private List<MeetingSummaryDTO> recentMeetings;
    private List<DepartmentTaskRatioDTO> tasksPerMeetingRatio;
    private double meetingEfficiencyScore;
    private long meetingEfficiencyCompletedTasks;
    private long meetingEfficiencyTotalTasks;
    private List<AttendanceTaskCorrelationDTO> attendanceCompletionCorrelation;
    private List<DepartmentProductivityMatrixDTO> departmentProductivityMatrix;
    private List<MeetingTypeImpactDTO> meetingTypeImpact;
    private List<BacklogTrendDTO> backlogTrend;
    private List<StatusCountDTO> taskStatusDistribution;
    private List<MonthlyCountDTO> meetingFrequency;
    private List<DepartmentFinancialYearTrendDTO> departmentFinancialYearTrend;
    private List<MeetingSummaryDTO> allMeetingsDirectory;

    public CollectorDashboardDTO() {
    }

    public CollectorDashboardDTO(long totalMeetings, long totalMeetingsThisMonth, long totalTasks, long completedTasks, 
                                 long activeTasks, long inProgressTasks, long plannedMeetingsCount, long ongoingMeetingsCount, 
                                 long completedMeetingsCount, long cancelledMeetingsCount, double overallCompletionRate, 
                                 long criticalOverdueTasks, List<DepartmentPerformanceDTO> departmentPerformance, 
                                 List<EmployeePerformanceDTO> employeePerformance, List<MeetingSummaryDTO> recentMeetings, List<DepartmentTaskRatioDTO> tasksPerMeetingRatio, 
                                 double meetingEfficiencyScore, long meetingEfficiencyCompletedTasks, 
                                 long meetingEfficiencyTotalTasks, List<AttendanceTaskCorrelationDTO> attendanceCompletionCorrelation, 
                                 List<DepartmentProductivityMatrixDTO> departmentProductivityMatrix, 
                                 List<MeetingTypeImpactDTO> meetingTypeImpact, List<BacklogTrendDTO> backlogTrend,
                                 List<StatusCountDTO> taskStatusDistribution, List<MonthlyCountDTO> meetingFrequency,
                                 List<DepartmentFinancialYearTrendDTO> departmentFinancialYearTrend,
                                 List<MeetingSummaryDTO> allMeetingsDirectory) {
        this.totalMeetings = totalMeetings;
        this.totalMeetingsThisMonth = totalMeetingsThisMonth;
        this.totalTasks = totalTasks;
        this.completedTasks = completedTasks;
        this.activeTasks = activeTasks;
        this.inProgressTasks = inProgressTasks;
        this.plannedMeetingsCount = plannedMeetingsCount;
        this.ongoingMeetingsCount = ongoingMeetingsCount;
        this.completedMeetingsCount = completedMeetingsCount;
        this.cancelledMeetingsCount = cancelledMeetingsCount;
        this.overallCompletionRate = overallCompletionRate;
        this.criticalOverdueTasks = criticalOverdueTasks;
        this.departmentPerformance = departmentPerformance;
        this.employeePerformance = employeePerformance;
        this.recentMeetings = recentMeetings;
        this.tasksPerMeetingRatio = tasksPerMeetingRatio;
        this.meetingEfficiencyScore = meetingEfficiencyScore;
        this.meetingEfficiencyCompletedTasks = meetingEfficiencyCompletedTasks;
        this.meetingEfficiencyTotalTasks = meetingEfficiencyTotalTasks;
        this.attendanceCompletionCorrelation = attendanceCompletionCorrelation;
        this.departmentProductivityMatrix = departmentProductivityMatrix;
        this.meetingTypeImpact = meetingTypeImpact;
        this.backlogTrend = backlogTrend;
        this.taskStatusDistribution = taskStatusDistribution;
        this.meetingFrequency = meetingFrequency;
        this.departmentFinancialYearTrend = departmentFinancialYearTrend;
        this.allMeetingsDirectory = allMeetingsDirectory;
    }

    // Getters and Setters
    public List<MeetingSummaryDTO> getAllMeetingsDirectory() { return allMeetingsDirectory; }
    public void setAllMeetingsDirectory(List<MeetingSummaryDTO> allMeetingsDirectory) { this.allMeetingsDirectory = allMeetingsDirectory; }
    
    public long getPlannedMeetingsCount() { return plannedMeetingsCount; }
    public void setPlannedMeetingsCount(long plannedMeetingsCount) { this.plannedMeetingsCount = plannedMeetingsCount; }
    public long getTotalMeetings() { return totalMeetings; }
    public void setTotalMeetings(long totalMeetings) { this.totalMeetings = totalMeetings; }
    public long getTotalMeetingsThisMonth() { return totalMeetingsThisMonth; }
    public void setTotalMeetingsThisMonth(long totalMeetingsThisMonth) { this.totalMeetingsThisMonth = totalMeetingsThisMonth; }
    public long getTotalTasks() { return totalTasks; }
    public void setTotalTasks(long totalTasks) { this.totalTasks = totalTasks; }
    public long getCompletedTasks() { return completedTasks; }
    public void setCompletedTasks(long completedTasks) { this.completedTasks = completedTasks; }
    public long getActiveTasks() { return activeTasks; }
    public void setActiveTasks(long activeTasks) { this.activeTasks = activeTasks; }
    public long getInProgressTasks() { return inProgressTasks; }
    public void setInProgressTasks(long inProgressTasks) { this.inProgressTasks = inProgressTasks; }
    public long getOngoingMeetingsCount() { return ongoingMeetingsCount; }
    public void setOngoingMeetingsCount(long ongoingMeetingsCount) { this.ongoingMeetingsCount = ongoingMeetingsCount; }
    public long getCompletedMeetingsCount() { return completedMeetingsCount; }
    public void setCompletedMeetingsCount(long completedMeetingsCount) { this.completedMeetingsCount = completedMeetingsCount; }
    public long getCancelledMeetingsCount() { return cancelledMeetingsCount; }
    public void setCancelledMeetingsCount(long cancelledMeetingsCount) { this.cancelledMeetingsCount = cancelledMeetingsCount; }
    public double getOverallCompletionRate() { return overallCompletionRate; }
    public void setOverallCompletionRate(double overallCompletionRate) { this.overallCompletionRate = overallCompletionRate; }
    public long getCriticalOverdueTasks() { return criticalOverdueTasks; }
    public void setCriticalOverdueTasks(long criticalOverdueTasks) { this.criticalOverdueTasks = criticalOverdueTasks; }
    public List<DepartmentPerformanceDTO> getDepartmentPerformance() { return departmentPerformance; }
    public void setDepartmentPerformance(List<DepartmentPerformanceDTO> departmentPerformance) { this.departmentPerformance = departmentPerformance; }
    public List<EmployeePerformanceDTO> getEmployeePerformance() { return employeePerformance; }
    public void setEmployeePerformance(List<EmployeePerformanceDTO> employeePerformance) { this.employeePerformance = employeePerformance; }
    public List<MeetingSummaryDTO> getRecentMeetings() { return recentMeetings; }
    public void setRecentMeetings(List<MeetingSummaryDTO> recentMeetings) { this.recentMeetings = recentMeetings; }
    public List<DepartmentTaskRatioDTO> getTasksPerMeetingRatio() { return tasksPerMeetingRatio; }
    public void setTasksPerMeetingRatio(List<DepartmentTaskRatioDTO> tasksPerMeetingRatio) { this.tasksPerMeetingRatio = tasksPerMeetingRatio; }
    public double getMeetingEfficiencyScore() { return meetingEfficiencyScore; }
    public void setMeetingEfficiencyScore(double meetingEfficiencyScore) { this.meetingEfficiencyScore = meetingEfficiencyScore; }
    public long getMeetingEfficiencyCompletedTasks() { return meetingEfficiencyCompletedTasks; }
    public void setMeetingEfficiencyCompletedTasks(long meetingEfficiencyCompletedTasks) { this.meetingEfficiencyCompletedTasks = meetingEfficiencyCompletedTasks; }
    public long getMeetingEfficiencyTotalTasks() { return meetingEfficiencyTotalTasks; }
    public void setMeetingEfficiencyTotalTasks(long meetingEfficiencyTotalTasks) { this.meetingEfficiencyTotalTasks = meetingEfficiencyTotalTasks; }
    public List<AttendanceTaskCorrelationDTO> getAttendanceCompletionCorrelation() { return attendanceCompletionCorrelation; }
    public void setAttendanceCompletionCorrelation(List<AttendanceTaskCorrelationDTO> attendanceCompletionCorrelation) { this.attendanceCompletionCorrelation = attendanceCompletionCorrelation; }
    public List<DepartmentProductivityMatrixDTO> getDepartmentProductivityMatrix() { return departmentProductivityMatrix; }
    public void setDepartmentProductivityMatrix(List<DepartmentProductivityMatrixDTO> departmentProductivityMatrix) { this.departmentProductivityMatrix = departmentProductivityMatrix; }
    public List<MeetingTypeImpactDTO> getMeetingTypeImpact() { return meetingTypeImpact; }
    public void setMeetingTypeImpact(List<MeetingTypeImpactDTO> meetingTypeImpact) { this.meetingTypeImpact = meetingTypeImpact; }
    public List<BacklogTrendDTO> getBacklogTrend() { return backlogTrend; }
    public void setBacklogTrend(List<BacklogTrendDTO> backlogTrend) { this.backlogTrend = backlogTrend; }
    public List<StatusCountDTO> getTaskStatusDistribution() { return taskStatusDistribution; }
    public void setTaskStatusDistribution(List<StatusCountDTO> taskStatusDistribution) { this.taskStatusDistribution = taskStatusDistribution; }
    public List<MonthlyCountDTO> getMeetingFrequency() { return meetingFrequency; }
    public void setMeetingFrequency(List<MonthlyCountDTO> meetingFrequency) { this.meetingFrequency = meetingFrequency; }
    public List<DepartmentFinancialYearTrendDTO> getDepartmentFinancialYearTrend() { return departmentFinancialYearTrend; }
    public void setDepartmentFinancialYearTrend(List<DepartmentFinancialYearTrendDTO> departmentFinancialYearTrend) { this.departmentFinancialYearTrend = departmentFinancialYearTrend; }
}
