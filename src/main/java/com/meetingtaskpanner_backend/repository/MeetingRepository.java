package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.dto.dashboard.MeetingSummaryDTO;
import com.meetingtaskpanner_backend.entity.Meeting;
import com.meetingtaskpanner_backend.entity.MeetingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    boolean existsByDepartment_Id(Long departmentId);

    @Query("SELECT COUNT(m) FROM Meeting m WHERE FUNCTION('MONTH', m.meetingDate) = FUNCTION('MONTH', CURRENT_DATE) AND FUNCTION('YEAR', m.meetingDate) = FUNCTION('YEAR', CURRENT_DATE)")
    long countMeetingsThisMonth();

    @Query("SELECT COUNT(m) FROM Meeting m WHERE m.userId = :organizerId")
    long countMeetingsByOrganizerCount(@Param("organizerId") Long organizerId);

    @Query("SELECT COUNT(m) FROM Meeting m WHERE m.userId = :organizerId AND m.meetingDate >= CURRENT_DATE")
    long countUpcomingMeetingsByOrganizer(@Param("organizerId") Long organizerId);

    @Query("SELECT COUNT(m) FROM Meeting m WHERE m.userId = :organizerId AND m.status = com.meetingtaskpanner_backend.entity.MeetingStatus.PLANNED")
    long countPendingAttendanceByOrganizer(@Param("organizerId") Long organizerId);

    @Query("SELECT COUNT(m) FROM Meeting m WHERE m.status = :status")
    long countByStatus(@Param("status") MeetingStatus status);

    @Query("SELECT COUNT(m) FROM Meeting m WHERE m.userId = :userId AND m.status = :status")
    long countByUserIdAndStatus(@Param("userId") Long userId, @Param("status") MeetingStatus status);

    @Query("SELECT m FROM Meeting m WHERE m.userId = :organizerId ORDER BY m.id DESC")
    List<Meeting> findMeetingsByOrganizer(@Param("organizerId") Long organizerId);
    
    @Query("SELECT m FROM Meeting m ORDER BY m.id DESC")
    List<Meeting> findRecentMeetings();

    @Query("SELECT m FROM Meeting m WHERE " +
           "(:search IS NULL OR LOWER(m.title) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(m.agenda) LIKE LOWER(CONCAT('%', :search, '%'))) AND " +
           "(:status IS NULL OR m.status = :status) AND " +
           "(:department IS NULL OR LOWER(m.department.name) = LOWER(:department)) AND " +
           "(:date IS NULL OR m.meetingDate = :date) AND " +
           "(:attendeeId IS NULL OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meetingId = m.id AND mp.userId = :attendeeId)) " +
           "ORDER BY m.id DESC")
    org.springframework.data.domain.Page<Meeting> findAllWithFilters(
            @Param("search") String search,
            @Param("status") MeetingStatus status,
            @Param("department") String department,
            @Param("date") java.time.LocalDate date,
            @Param("attendeeId") Long attendeeId,
            org.springframework.data.domain.Pageable pageable);

    @Query("SELECT mp.userId FROM MeetingParticipant mp WHERE mp.meetingId = :meetingId")
    List<Long> findAttendeeIdsByMeetingId(@Param("meetingId") Long meetingId);

    @Query("SELECT m FROM Meeting m WHERE EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meetingId = m.id AND mp.userId = :userId) ORDER BY m.id DESC")
    Page<Meeting> findByAttendeeId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT m FROM Meeting m WHERE m.status IN :statuses AND (m.meetingDate < :today OR (m.meetingDate = :today AND m.startTime < :now))")
    List<Meeting> findExpiredMeetings(@Param("statuses") List<MeetingStatus> statuses,
                                      @Param("today") java.time.LocalDate today,
                                      @Param("now") java.time.LocalTime now);
}
