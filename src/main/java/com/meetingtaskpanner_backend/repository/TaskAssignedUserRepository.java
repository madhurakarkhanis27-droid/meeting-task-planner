
package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.TaskAssignedUser;
import com.meetingtaskpanner_backend.entity.TaskStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskAssignedUserRepository
        extends JpaRepository<TaskAssignedUser, Long> {

    List<TaskAssignedUser> findByUserId(Long userId);

    Optional<TaskAssignedUser> findByTaskIdAndUserId(
            Long taskId, Long userId);

    List<TaskAssignedUser> findByUserIdAndStatusIn(
            Long userId, List<TaskStatus> statuses);

    List<TaskAssignedUser> findByTaskId(Long taskId);

    void deleteByTaskId(Long taskId);

    void deleteByTaskIdIn(List<Long> taskIds);
}
