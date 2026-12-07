package com.meetingtaskpanner_backend.util;

import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class SecurityUtils {

    private final UserRepository userRepository;

    public SecurityUtils(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<User> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getPrincipal().equals("anonymousUser")) {
            return Optional.empty();
        }

        String email = authentication.getName();
        return userRepository.findByEmail(email);
    }

    public Long getCurrentUserId() {
        return getCurrentUser().map(User::getId).orElse(null);
    }

    public String getCurrentUserRole() {
        return getCurrentUser().map(user -> "ROLE_" + user.getRole().name()).orElse(null);
    }

    public boolean isOrganizer() {
        String role = getCurrentUserRole();
        return "ROLE_ORGANIZER".equals(role);
    }

    public boolean isCollector() {
        String role = getCurrentUserRole();
        return "ROLE_COLLECTOR".equals(role);
    }

    public boolean isAdmin() {
        String role = getCurrentUserRole();
        return "ROLE_ADMIN".equals(role);
    }

    public boolean isProjectManager() {
        String role = getCurrentUserRole();
        return "ROLE_PROJECT_MANAGER".equals(role);
    }

    public boolean isTeamLead() {
        String role = getCurrentUserRole();
        return "ROLE_TEAM_LEAD".equals(role);
    }

    public boolean isEmployee() {
        String role = getCurrentUserRole();
        return "ROLE_EMPLOYEE".equals(role);
    }

    public boolean isHOD() {
        String role = getCurrentUserRole();
        return "ROLE_HOD".equals(role);
    }

    public boolean isAdminOrCollector() {
        return isOrganizer() || isCollector();
    }

    public boolean isPrivilegedUser() {
        return isAdmin() || isOrganizer() || isCollector();
    }
}
