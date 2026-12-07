package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByMeetingId(Long meetingId);
    
    List<Attendance> findByMeetingIdIn(List<Long> meetingIds);

    Optional<Attendance> findByMeetingIdAndUserId(Long meetingId, Long userId);

    @Modifying
    @Query("DELETE FROM Attendance a WHERE a.meetingId = :meetingId")
    void deleteByMeetingId(@Param("meetingId") Long meetingId);

    @Modifying
    @Query("DELETE FROM Attendance a WHERE a.userId IN :userIds")
    void deleteByUserIdIn(@Param("userIds") List<Long> userIds);
}
