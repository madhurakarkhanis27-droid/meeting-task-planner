package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.ProjectTeam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectTeamRepository extends JpaRepository<ProjectTeam, Long> {

    List<ProjectTeam> findByProjectId(Long projectId);

    List<ProjectTeam> findByTeamId(Long teamId);

    boolean existsByProjectIdAndTeamId(Long projectId, Long teamId);
}
