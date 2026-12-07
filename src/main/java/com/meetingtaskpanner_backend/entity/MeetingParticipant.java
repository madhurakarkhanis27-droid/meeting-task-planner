package com.meetingtaskpanner_backend.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "meeting_attendance_list",
    uniqueConstraints = @UniqueConstraint(columnNames = {"meeting_id", "user_id"}),
    indexes = {
        @Index(name = "idx_meeting_part_meeting_id", columnList = "meeting_id"),
        @Index(name = "idx_meeting_part_user_id", columnList = "user_id")
    }
)
public class MeetingParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "meeting_id", nullable = false)
    private Long meetingId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    public MeetingParticipant() {
    }

    public MeetingParticipant(Long meetingId, Long userId) {
        this.meetingId = meetingId;
        this.userId = userId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getMeetingId() {
        return meetingId;
    }

    public void setMeetingId(Long meetingId) {
        this.meetingId = meetingId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}
