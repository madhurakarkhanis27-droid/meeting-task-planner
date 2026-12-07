
package com.meetingtaskpanner_backend.dto;

public class TaskAssignmentRecommendationDTO {

    private Long userId;
    private String employeeName;
    private int matchingSkills;
    private int totalRequiredSkills;
    private int activeTaskCount;
    private double skillMatchPercentage;
    private double recommendationScore;
    private boolean available;

    public TaskAssignmentRecommendationDTO() {
    }

    public TaskAssignmentRecommendationDTO(
            Long userId,
            String employeeName,
            int matchingSkills,
            int totalRequiredSkills,
            int activeTaskCount,
            double skillMatchPercentage,
            double recommendationScore,
            boolean available) {

        this.userId = userId;
        this.employeeName = employeeName;
        this.matchingSkills = matchingSkills;
        this.totalRequiredSkills = totalRequiredSkills;
        this.activeTaskCount = activeTaskCount;
        this.skillMatchPercentage = skillMatchPercentage;
        this.recommendationScore = recommendationScore;
        this.available = available;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public int getMatchingSkills() {
        return matchingSkills;
    }

    public void setMatchingSkills(int matchingSkills) {
        this.matchingSkills = matchingSkills;
    }

    public int getTotalRequiredSkills() {
        return totalRequiredSkills;
    }

    public void setTotalRequiredSkills(int totalRequiredSkills) {
        this.totalRequiredSkills = totalRequiredSkills;
    }

    public int getActiveTaskCount() {
        return activeTaskCount;
    }

    public void setActiveTaskCount(int activeTaskCount) {
        this.activeTaskCount = activeTaskCount;
    }

    public double getSkillMatchPercentage() {
        return skillMatchPercentage;
    }

    public void setSkillMatchPercentage(double skillMatchPercentage) {
        this.skillMatchPercentage = skillMatchPercentage;
    }

    public double getRecommendationScore() {
        return recommendationScore;
    }

    public void setRecommendationScore(double recommendationScore) {
        this.recommendationScore = recommendationScore;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
