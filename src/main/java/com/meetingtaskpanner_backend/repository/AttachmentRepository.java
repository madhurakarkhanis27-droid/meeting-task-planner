package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.Attachment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findByMeetingId(Long meetingId);
    List<Attachment> findByTaskId(Long taskId);

    Page<Attachment> findByMeetingId(Long meetingId, Pageable pageable);
    Page<Attachment> findByTaskId(Long taskId, Pageable pageable);

    @Modifying
    @Query("DELETE FROM Attachment a WHERE a.meetingId = :meetingId")
    void deleteByMeetingId(@Param("meetingId") Long meetingId);

    @Modifying
    @Query("DELETE FROM Attachment a WHERE a.taskId = :taskId")
    void deleteByTaskId(@Param("taskId") Long taskId);
    
    @Modifying
    @Query("DELETE FROM Attachment a WHERE a.taskId IN :taskIds")
    void deleteByTaskIdIn(@Param("taskIds") List<Long> taskIds);
}
