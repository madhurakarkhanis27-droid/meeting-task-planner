package com.meetingtaskpanner_backend.dto.dashboard;

import java.util.List;

public class EmployeeDashboardDTO {
    private List<TaskSummaryDTO> todoTasks;
    private List<TaskSummaryDTO> inProgressTasks;
    private List<TaskSummaryDTO> completedTasks;
    private long upcomingMeetingsCount;

    public EmployeeDashboardDTO() {
    }

    public EmployeeDashboardDTO(List<TaskSummaryDTO> todoTasks, List<TaskSummaryDTO> inProgressTasks, 
                                List<TaskSummaryDTO> completedTasks, long upcomingMeetingsCount) {
        this.todoTasks = todoTasks;
        this.inProgressTasks = inProgressTasks;
        this.completedTasks = completedTasks;
        this.upcomingMeetingsCount = upcomingMeetingsCount;
    }

    public List<TaskSummaryDTO> getTodoTasks() {
        return todoTasks;
    }

    public void setTodoTasks(List<TaskSummaryDTO> todoTasks) {
        this.todoTasks = todoTasks;
    }

    public List<TaskSummaryDTO> getInProgressTasks() {
        return inProgressTasks;
    }

    public void setInProgressTasks(List<TaskSummaryDTO> inProgressTasks) {
        this.inProgressTasks = inProgressTasks;
    }

    public List<TaskSummaryDTO> getCompletedTasks() {
        return completedTasks;
    }

    public void setCompletedTasks(List<TaskSummaryDTO> completedTasks) {
        this.completedTasks = completedTasks;
    }

    public long getUpcomingMeetingsCount() {
        return upcomingMeetingsCount;
    }

    public void setUpcomingMeetingsCount(long upcomingMeetingsCount) {
        this.upcomingMeetingsCount = upcomingMeetingsCount;
    }
}
