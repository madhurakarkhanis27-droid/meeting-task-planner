
package com.meetingtaskpanner_backend.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.meetingtaskpanner_backend.client.EmployeeRecommendationClient;
import com.meetingtaskpanner_backend.entity.Project;
import com.meetingtaskpanner_backend.entity.ProjectMember;
import com.meetingtaskpanner_backend.repository.ProjectMemberRepository;
import com.meetingtaskpanner_backend.repository.ProjectRepository;
import com.meetingtaskpanner_backend.util.SecurityUtils;

@Service
public class EmployeeRecommendationService {

    private final EmployeeRecommendationClient recommendationClient;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectRepository projectRepository;
    private final SecurityUtils securityUtils;

    public EmployeeRecommendationService(
            EmployeeRecommendationClient recommendationClient,
            ProjectMemberRepository projectMemberRepository,
            ProjectRepository projectRepository,
            SecurityUtils securityUtils) {

        this.recommendationClient = recommendationClient;
        this.projectMemberRepository = projectMemberRepository;
        this.projectRepository = projectRepository;
        this.securityUtils = securityUtils;
    }

    // Organization-wide employee recommendations
    public Map<String, Object> recommendEmployees(
            List<String> requiredSkills) {

        validateSkills(requiredSkills);

        return recommendationClient.recommendEmployees(requiredSkills);
    }

    // Project-specific employee recommendations
    public Map<String, Object> recommendProjectEmployees(
            Long projectId,
            List<String> requiredSkills) {

        if (projectId == null) {
            throw new IllegalArgumentException("Project ID is required.");
        }

        validateSkills(requiredSkills);

        // Step 1: Get the requested project
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Project not found: " + projectId
                        )
                );

        // Step 2: Get the logged-in user's ID
        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null) {
            throw new AccessDeniedException(
                    "You must be logged in to access project recommendations."
            );
        }

        // Step 3: Verify project ownership
        if (!Objects.equals(project.getManagerId(), currentUserId)) {
            throw new AccessDeniedException(
                    "You are not authorized to access recommendations for this project."
            );
        }

        // Step 4: Retrieve project members
        List<ProjectMember> projectMembers =
                projectMemberRepository.findByProjectId(projectId);

        Set<Long> projectUserIds = new HashSet<>();

        for (ProjectMember member : projectMembers) {
            projectUserIds.add(member.getUserId());
        }

        // Step 5: Get recommendations from FastAPI
        Map<String, Object> response =
                recommendationClient.recommendEmployees(requiredSkills);

        // Step 6: Filter recommendations by project membership
        Object recommendationObject = response.get("recommendations");

        List<Map<String, Object>> filteredRecommendations =
                new ArrayList<>();

        if (recommendationObject instanceof List<?> recommendations) {

            for (Object item : recommendations) {

                if (!(item instanceof Map<?, ?> recommendation)) {
                    continue;
                }

                Object userIdObject = recommendation.get("user_id");

                if (userIdObject instanceof Number userIdNumber) {

                    Long userId = userIdNumber.longValue();

                    if (projectUserIds.contains(userId)) {

                        Map<String, Object> employee =
                                new LinkedHashMap<>();

                        recommendation.forEach((key, value) ->
                                employee.put(String.valueOf(key), value)
                        );

                        filteredRecommendations.add(employee);
                    }
                }
            }
        }

        // Step 7: Return filtered recommendations
        Map<String, Object> filteredResponse =
                new LinkedHashMap<>(response);

        filteredResponse.put("project_id", projectId);
        filteredResponse.put(
                "total_employees",
                filteredRecommendations.size()
        );
        filteredResponse.put(
                "recommendations",
                filteredRecommendations
        );

        return filteredResponse;
    }

    private void validateSkills(List<String> requiredSkills) {

        if (requiredSkills == null ||
                requiredSkills.isEmpty() ||
                requiredSkills.stream().allMatch(
                        skill -> skill == null || skill.isBlank())) {

            throw new IllegalArgumentException(
                    "At least one required skill must be provided."
            );
        }
    }
}
