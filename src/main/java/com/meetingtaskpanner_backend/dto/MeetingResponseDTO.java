package com.meetingtaskpanner_backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.meetingtaskpanner_backend.entity.MeetingMode;
import com.meetingtaskpanner_backend.entity.MeetingStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class MeetingResponseDTO {
    @JsonProperty("id")
    private Long id;

    @JsonProperty("title")
    private String title;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("meetingDate")
    private LocalDate meetingDate;

    @JsonFormat(pattern = "HH:mm")
    @JsonProperty("startTime")
    private LocalTime startTime;

    @JsonFormat(pattern = "HH:mm")
    @JsonProperty("endTime")
    private LocalTime endTime;

    @JsonProperty("durationMinutes")
    private Integer durationMinutes;

    @JsonProperty("mode")
    private MeetingMode mode;

    @JsonProperty("isVirtual")
    private boolean isVirtual;

    @JsonProperty("venue")
    private String venue;

    @JsonProperty("meetingLink")
    private String meetingLink;

    @JsonProperty("status")
    private MeetingStatus status;

    @JsonProperty("department")
    private String department;

    @JsonProperty("agenda")
    private String agenda;

    @JsonProperty("previousMeetingId")
    private Long previousMeetingId;

    @JsonProperty("userId")
    private Long userId;

    @JsonProperty("attendees")
    private List<UserSummaryDTO> attendees;

    @JsonProperty("attendanceCount")
    private long attendanceCount;

    @JsonProperty("tasksCount")
    private long tasksCount;

    @JsonProperty("createdBy")
    private String createdBy;

    @JsonProperty("updatedBy")
    private String updatedBy;

    @JsonProperty("createdAt")
    private LocalDateTime createdAt;

    @JsonProperty("updatedAt")
    private LocalDateTime updatedAt;

    public MeetingResponseDTO() {
    }

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public LocalDate getMeetingDate() {
		return meetingDate;
	}

	public void setMeetingDate(LocalDate meetingDate) {
		this.meetingDate = meetingDate;
	}

	public LocalTime getStartTime() {
		return startTime;
	}

	public void setStartTime(LocalTime startTime) {
		this.startTime = startTime;
	}

	public LocalTime getEndTime() {
		return endTime;
	}

	public void setEndTime(LocalTime endTime) {
		this.endTime = endTime;
	}

	public Integer getDurationMinutes() {
		return durationMinutes;
	}

	public void setDurationMinutes(Integer durationMinutes) {
		this.durationMinutes = durationMinutes;
	}

	public MeetingMode getMode() {
		return mode;
	}

	public void setMode(MeetingMode mode) {
		this.mode = mode;
	}

	public boolean isVirtual() {
		return isVirtual;
	}

	public void setVirtual(boolean isVirtual) {
		this.isVirtual = isVirtual;
	}

	public String getVenue() {
		return venue;
	}

	public void setVenue(String venue) {
		this.venue = venue;
	}

	public String getMeetingLink() {
		return meetingLink;
	}

	public void setMeetingLink(String meetingLink) {
		this.meetingLink = meetingLink;
	}

	public MeetingStatus getStatus() {
		return status;
	}

	public void setStatus(MeetingStatus status) {
		this.status = status;
	}

	public String getDepartment() {
		return department;
	}

	public void setDepartment(String department) {
		this.department = department;
	}

	public String getAgenda() {
		return agenda;
	}

	public void setAgenda(String agenda) {
	this.agenda = agenda;
	}

	public Long getPreviousMeetingId() {
		return previousMeetingId;
	}

	public void setPreviousMeetingId(Long previousMeetingId) {
		this.previousMeetingId = previousMeetingId;
	}

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

	public List<UserSummaryDTO> getAttendees() {		return attendees;
	}

	public void setAttendees(List<UserSummaryDTO> attendees) {
		this.attendees = attendees;
	}

	public long getAttendanceCount() {
		return attendanceCount;
	}

	public void setAttendanceCount(long attendanceCount) {
		this.attendanceCount = attendanceCount;
	}

	public long getTasksCount() {
		return tasksCount;
	}

	public void setTasksCount(long tasksCount) {
		this.tasksCount = tasksCount;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}

	public String getUpdatedBy() {
		return updatedBy;
	}

	public void setUpdatedBy(String updatedBy) {
		this.updatedBy = updatedBy;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}
	
}
