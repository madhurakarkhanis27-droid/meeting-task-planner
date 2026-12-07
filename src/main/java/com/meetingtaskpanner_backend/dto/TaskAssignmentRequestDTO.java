
package com.meetingtaskpanner_backend.dto;

import java.util.List;

public class TaskAssignmentRequestDTO {

    private List<Long> requiredSkillIds;

    public TaskAssignmentRequestDTO() {
    }

    public TaskAssignmentRequestDTO(List<Long> requiredSkillIds) {
        this.requiredSkillIds = requiredSkillIds;
    }

    public List<Long> getRequiredSkillIds() {
        return requiredSkillIds;
    }

    public void setRequiredSkillIds(List<Long> requiredSkillIds) {
        this.requiredSkillIds = requiredSkillIds;
    }
}
