
package com.meetingtaskpanner_backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.validation.annotation.Validated;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.meetingtaskpanner_backend.service.EmployeeRecommendationService;

@RestController
@RequestMapping("/api/employee-recommendation")
@Tag(
    name = "Employee Task Recommendation",
    description = "Recommend suitable employees based on skills and workload"
)
@Validated
public class EmployeeRecommendationController {

    private final EmployeeRecommendationService recommendationService;

    public EmployeeRecommendationController(
            EmployeeRecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    // Organization-wide employee recommendations
    @PostMapping("/recommend")
    @PreAuthorize("isAuthenticated()")
    @Operation(
        summary = "Get organization-wide employee recommendations"
    )
    public ResponseEntity<Map<String, Object>> recommendEmployees(
            @RequestBody Map<String, List<String>> request,
            @RequestHeader("X-XSRF-TOKEN") String csrfToken) {

        List<String> requiredSkills = request.get("required_skills");

        Map<String, Object> recommendations =
                recommendationService.recommendEmployees(requiredSkills);

        return ResponseEntity.ok(recommendations);
    }

    // Project-specific employee recommendations
    @PostMapping("/project/{projectId}/recommend")
    @PreAuthorize("hasRole('PROJECT_MANAGER')")
    @Operation(
        summary = "Get employee recommendations for a specific project",
        description = "Returns ranked employees who are already members of the specified project."
    )
    public ResponseEntity<Map<String, Object>> recommendProjectEmployees(
            @PathVariable Long projectId,
            @RequestBody Map<String, List<String>> request,
            @RequestHeader("X-XSRF-TOKEN") String csrfToken) {

        List<String> requiredSkills = request.get("required_skills");

        Map<String, Object> recommendations =
                recommendationService.recommendProjectEmployees(
                        projectId,
                        requiredSkills
                );

        return ResponseEntity.ok(recommendations);
    }
}
