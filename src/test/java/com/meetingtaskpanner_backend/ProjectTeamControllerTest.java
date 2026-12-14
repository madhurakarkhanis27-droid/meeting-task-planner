package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.entity.ProjectTeam;
import com.meetingtaskpanner_backend.service.ProjectTeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:projectteamtestdb;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwtSecret=SecretKeyToGenJWTsForMeetingTaskPlannerApplication2026"
})
@AutoConfigureMockMvc
class ProjectTeamControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProjectTeamService projectTeamService;

    @BeforeEach
    void prepareAssignmentResponse() {
        ProjectTeam assignment = new ProjectTeam();
        assignment.setId(1L);
        assignment.setTeamId(5L);
        assignment.setProjectId(21L);
        when(projectTeamService.getTeamProjects(5L)).thenReturn(List.of(assignment));
    }

    @ParameterizedTest
    @ValueSource(strings = {"EMPLOYEE", "TEAM_LEAD", "PROJECT_MANAGER", "ORGANIZER", "COLLECTOR", "HOD", "ADMIN"})
    void allRequiredCompanyRolesCanReadTeamProjectAssignments(String role) throws Exception {
        mockMvc.perform(get("/api/project-teams/team/5")
                        .with(user("reader").roles(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectId").value(21));

        verify(projectTeamService).getTeamProjects(5L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"EMPLOYEE", "TEAM_LEAD", "PROJECT_MANAGER", "ORGANIZER", "COLLECTOR", "HOD", "ADMIN"})
    void allAuthenticatedRolesCanReadProjectTeamAssignments(String role) throws Exception {
        ProjectTeam assignment = new ProjectTeam();
        assignment.setProjectId(21L);
        assignment.setTeamId(5L);
        when(projectTeamService.getProjectTeams(21L)).thenReturn(List.of(assignment));

        mockMvc.perform(get("/api/project-teams/project/21")
                        .with(user("reader").roles(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].teamId").value(5));
    }

    @org.junit.jupiter.api.Test
    void unauthenticatedUserCannotReadTeamProjectAssignments() throws Exception {
        mockMvc.perform(get("/api/project-teams/team/5"))
                .andExpect(status().isUnauthorized());

        verify(projectTeamService, never()).getTeamProjects(anyLong());
    }

    @org.junit.jupiter.api.Test
    void employeeCannotCreateTeamProjectAssignment() throws Exception {
        mockMvc.perform(post("/api/project-teams")
                        .with(user("employee").roles("EMPLOYEE"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":7,\"teamId\":5}"))
                .andExpect(status().isForbidden());

        verify(projectTeamService, never()).assignTeam(anyLong(), anyLong());
    }

    @org.junit.jupiter.api.Test
    void employeeCannotDeleteTeamProjectAssignment() throws Exception {
        mockMvc.perform(delete("/api/project-teams/1")
                        .with(user("employee").roles("EMPLOYEE"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        verify(projectTeamService, never()).removeTeamAssignment(anyLong());
    }
}
