package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.MeetingNote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MeetingNoteRepository extends JpaRepository<MeetingNote, Long> {
    List<MeetingNote> findByMeetingId(Long meetingId);

    Page<MeetingNote> findByMeetingId(Long meetingId, Pageable pageable);

    @Modifying
    @Query("DELETE FROM MeetingNote n WHERE n.meetingId = :meetingId")
    void deleteByMeetingId(@Param("meetingId") Long meetingId);
}
