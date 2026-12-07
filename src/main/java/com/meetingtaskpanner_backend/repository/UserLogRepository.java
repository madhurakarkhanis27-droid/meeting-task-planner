package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.UserLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserLogRepository extends JpaRepository<UserLog, Long> {
    Page<UserLog> findByUserId(Long userId, Pageable pageable);
    Page<UserLog> findByAction(String action, Pageable pageable);
    
    @Query("SELECT ul FROM UserLog ul " +
           "LEFT JOIN User u ON ul.userId = u.id " +
           "WHERE (:search IS NULL OR " +
           "LOWER(ul.action) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(ul.details) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<UserLog> findAllWithSearch(@Param("search") String search, Pageable pageable);

    @Modifying
    @Query("DELETE FROM UserLog ul WHERE ul.userId IN :userIds")
    void deleteByUserIdIn(@Param("userIds") List<Long> userIds);
}
