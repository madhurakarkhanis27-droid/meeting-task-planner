
package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.EmployeeSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeSkillRepository
        extends JpaRepository<EmployeeSkill, Long> {

    List<EmployeeSkill> findByEmployeeId(Long employeeId);

    List<EmployeeSkill> findBySkillId(Long skillId);

    List<EmployeeSkill> findByEmployeeIdIn(List<Long> employeeIds);

    boolean existsByEmployeeIdAndSkillId(
            Long employeeId,
            Long skillId);
}
