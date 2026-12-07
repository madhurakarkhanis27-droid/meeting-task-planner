package com.meetingtaskpanner_backend.dto.dashboard;

public class DepartmentPerformanceDTO {
    private String department;
    private long total;
    private long completed;
    private double completionRate;

    public DepartmentPerformanceDTO() {
    }

    public DepartmentPerformanceDTO(String department, long total, long completed, double completionRate) {
        this.department = department;
        this.total = total;
        this.completed = completed;
        this.completionRate = completionRate;
    }

    public DepartmentPerformanceDTO(Object dept, long total, long completed, double completionRate) {
        this.department = (String) dept;
        this.total = total;
        this.completed = completed;
        this.completionRate = completionRate;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public long getCompleted() {
        return completed;
    }

    public void setCompleted(long completed) {
        this.completed = completed;
    }

    public double getCompletionRate() {
        return completionRate;
    }

    public void setCompletionRate(double completionRate) {
        this.completionRate = completionRate;
    }
}
