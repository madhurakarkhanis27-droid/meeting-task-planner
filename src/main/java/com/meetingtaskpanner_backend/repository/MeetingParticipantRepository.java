package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.MeetingParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MeetingParticipantRepository extends JpaRepository<MeetingParticipant, Long> {
    List<MeetingParticipant> findByMeetingId(Long meetingId);
    
    Optional<MeetingParticipant> findByMeetingIdAndUserId(Long meetingId, Long userId);
    
    List<MeetingParticipant> findByMeetingIdIn(List<Long> meetingIds);
    
    List<MeetingParticipant> findByUserIdIn(List<Long> userIds);

    List<MeetingParticipant> findByUserId(Long userId);

    @Modifying
    @Query("DELETE FROM MeetingParticipant mp WHERE mp.meetingId = :meetingId")
    void deleteByMeetingId(@Param("meetingId") Long meetingId);

    @Modifying
    @Query("DELETE FROM MeetingParticipant mp WHERE mp.meetingId = :meetingId AND mp.userId = :userId")
    void deleteByMeetingIdAndUserId(@Param("meetingId") Long meetingId, @Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM MeetingParticipant mp WHERE mp.userId IN :userIds")
    void deleteByUserIdIn(@Param("userIds") List<Long> userIds);
}
