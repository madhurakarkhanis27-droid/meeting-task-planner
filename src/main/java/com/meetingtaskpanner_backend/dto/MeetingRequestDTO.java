package com.meetingtaskpanner_backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.meetingtaskpanner_backend.entity.MeetingMode;
import com.meetingtaskpanner_backend.entity.MeetingStatus;
import com.meetingtaskpanner_backend.validation.FutureOrToday;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class MeetingRequestDTO {
    @NotBlank(message = "Title is required")
    @JsonProperty("title")
    private String title;

    @NotNull(message = "Date is required")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("meetingDate")
    private LocalDate meetingDate;

    @NotNull(message = "Start time is required")
    @JsonFormat(pattern = "HH:mm")
    @JsonProperty("startTime")
    private LocalTime startTime;

    @JsonFormat(pattern = "HH:mm")
    @JsonProperty("endTime")
    private LocalTime endTime;

    @NotNull(message = "Duration is required")
    @JsonProperty("durationMinutes")
    private Integer durationMinutes;

    @JsonProperty("mode")
    private MeetingMode mode;

    @JsonProperty("isVirtual")
    private Boolean isVirtual;

    @JsonProperty("venue")
    private String venue;

    @JsonProperty("meetingLink")
    private String meetingLink;

    @JsonProperty("status")
    private MeetingStatus status;

    @NotBlank(message = "Department is required")
    @JsonProperty("department")
    private String department;

    @JsonProperty("agenda")
    private String agenda;

    @JsonProperty("previousMeetingId")
    private Long previousMeetingId;

    @JsonProperty("attendeeIds")
    private List<Long> attendeeIds;

    public MeetingRequestDTO() {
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

	public Boolean getIsVirtual() {
		return isVirtual;
	}

	public void setIsVirtual(Boolean isVirtual) {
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

	public List<Long> getAttendeeIds() {		return attendeeIds;
	}

	public void setAttendeeIds(List<Long> attendeeIds) {
		this.attendeeIds = attendeeIds;
	}
}
