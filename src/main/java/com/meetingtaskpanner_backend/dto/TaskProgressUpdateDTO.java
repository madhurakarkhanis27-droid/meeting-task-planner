
package com.meetingtaskpanner_backend.dto;

public class TaskProgressUpdateDTO {

    private Integer progress;
    private String progressNotes;

    public TaskProgressUpdateDTO() {
    }

    public Integer getProgress() {
        return progress;
    }

    public void setProgress(Integer progress) {
        this.progress = progress;
    }

    public String getProgressNotes() {
        return progressNotes;
    }

    public void setProgressNotes(String progressNotes) {
        this.progressNotes = progressNotes;
    }
}
