package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.EmployeeAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EmployeeAvailabilityRepository
        extends JpaRepository<EmployeeAvailability, Long> {

    List<EmployeeAvailability> findByUserId(Long userId);

    List<EmployeeAvailability> findByAvailabilityDate(LocalDate date);

    Optional<EmployeeAvailability> findByUserIdAndAvailabilityDate(
            Long userId, LocalDate date);

    List<EmployeeAvailability> findByUserIdAndAvailabilityDateBetween(
            Long userId, LocalDate startDate, LocalDate endDate);
}
