
package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamRepository extends JpaRepository<Team, Long> {

    Optional<Team> findByName(String name);

    boolean existsByName(String name);

    List<Team> findByTeamLeadUserId(Long teamLeadUserId);
}
