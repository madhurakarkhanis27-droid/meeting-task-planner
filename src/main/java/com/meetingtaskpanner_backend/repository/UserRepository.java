
package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.entity.Role;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    // Find an active user by ID and role
    Optional<User> findByIdAndRole(Long id, Role role);

    /**
     * Bypasses the @SQLRestriction(is_active = true) filter.
     * Used to find users including inactive users.
     */
    @Query(value = "SELECT * FROM users WHERE email = :email LIMIT 1",
            nativeQuery = true)
    Optional<User> findByEmailIncludingInactive(
            @Param("email") String email);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query(value = "UPDATE users SET is_active = true WHERE id = :id",
            nativeQuery = true)
    int reactivateById(@Param("id") Long id);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("DELETE FROM User u WHERE u.id IN :ids")
    int deletePermanentlyByIdIn(@Param("ids") List<Long> ids);
}
