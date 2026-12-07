package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.Employee;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByUserId(Long userId);
    
    List<Employee> findByUserIdIn(List<Long> userIds);
    
    List<Employee> findByDepartment_NameIgnoreCase(String departmentName);

    boolean existsByDepartment_Id(Long departmentId);

    Page<Employee> findByDepartment_NameIgnoreCase(String departmentName, Pageable pageable);
    
    boolean existsByUserId(Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Transactional
    @Query(value = "update employees set department_id = :departmentId where user_id = :userId", nativeQuery = true)
    int updateDepartmentByUserId(@Param("userId") Long userId, @Param("departmentId") Long departmentId);

    @Modifying
    @Query("DELETE FROM Employee e WHERE e.userId IN :userIds")
    void deleteByUserIdIn(@Param("userIds") List<Long> userIds);
}
