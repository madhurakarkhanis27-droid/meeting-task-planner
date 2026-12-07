package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.EmployeeLeave;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmployeeLeaveRepository
        extends JpaRepository<EmployeeLeave, Long> {

    List<EmployeeLeave> findByUserId(Long userId);

    List<EmployeeLeave> findByStatus(String status);

    List<EmployeeLeave> findByUserIdAndStatus(
            Long userId, String status);

    List<EmployeeLeave> findByUserIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long userId, java.time.LocalDate date1,
            java.time.LocalDate date2);
}
