package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.entity.*;
import com.meetingtaskpanner_backend.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:projectvisibilitydb;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwtSecret=SecretKeyToGenJWTsForMeetingTaskPlannerApplication2026"
})
@AutoConfigureMockMvc
class ProjectVisibilityControllerTest {
    private static final List<String> ROLES = List.of(
            "EMPLOYEE", "HOD", "TEAM_LEAD", "PROJECT_MANAGER", "ORGANIZER", "COLLECTOR", "ADMIN");

    @Autowired MockMvc mockMvc;
    @MockBean ProjectService projectService;
    @MockBean ProjectMemberService projectMemberService;
    @MockBean ProjectTeamService projectTeamService;
    @MockBean TeamService teamService;
    @MockBean TeamMemberService teamMemberService;

    @BeforeEach
    void responses() {
        Project project = new Project(); project.setId(1L); project.setName("Apollo");
        project.setDescription("Company project");
        ProjectMember member = new ProjectMember(); member.setProjectId(1L); member.setUserId(11L);
        ProjectTeam projectTeam = new ProjectTeam(); projectTeam.setProjectId(1L); projectTeam.setTeamId(4L);
        Team team = new Team(); team.setId(4L); team.setName("Platform"); team.setTeamLeadUserId(12L);
        TeamMember teamMember = new TeamMember(); teamMember.setTeamId(4L); teamMember.setUserId(11L);
        when(projectService.getAllProjects()).thenReturn(List.of(project));
        when(projectService.getProjectById(1L)).thenReturn(project);
        when(projectMemberService.getProjectMembers(1L)).thenReturn(List.of(member));
        when(projectTeamService.getProjectTeams(1L)).thenReturn(List.of(projectTeam));
        when(teamService.getAllTeams()).thenReturn(List.of(team));
        when(teamService.getTeamById(4L)).thenReturn(team);
        when(teamMemberService.getTeamMembers(4L)).thenReturn(List.of(teamMember));
    }

    @Test
    void everyAuthenticatedRoleCanReadProjectsTeamsAndTeamMembers() throws Exception {
        for (String role : ROLES) {
            var requestUser = user("viewer").roles(role);
            mockMvc.perform(get("/api/projects").with(requestUser))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Apollo"));
            mockMvc.perform(get("/api/projects/1").with(requestUser))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.description").value("Company project"));
            mockMvc.perform(get("/api/project-members/project/1").with(requestUser))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].userId").value(11));
            mockMvc.perform(get("/api/project-teams/project/1").with(requestUser))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].teamId").value(4));
            mockMvc.perform(get("/api/teams").with(requestUser))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].teamLeadUserId").value(12));
            mockMvc.perform(get("/api/teams/4").with(requestUser))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.teamLeadUserId").value(12));
            mockMvc.perform(get("/api/team-members/team/4").with(requestUser))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].userId").value(11));
        }
    }

    @Test
    void unauthenticatedUsersCannotReadProjectOrTeamResources() throws Exception {
        mockMvc.perform(get("/api/projects")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/projects/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/project-members/project/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/project-teams/project/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/teams")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/teams/4")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/team-members/team/4")).andExpect(status().isUnauthorized());
    }

    @Test
    void employeeCannotCreateUpdateOrDeleteTeamsAndTeamMemberships() throws Exception {
        var employee = user("employee").roles("EMPLOYEE");
        mockMvc.perform(post("/api/teams").with(employee).with(csrf())
                        .contentType(APPLICATION_JSON).content("{\"name\":\"New team\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/teams/4").with(employee).with(csrf())
                        .contentType(APPLICATION_JSON).content("{\"name\":\"Platform\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/team-members").with(employee).with(csrf())
                        .contentType(APPLICATION_JSON).content("{\"teamId\":4,\"userId\":11}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/team-members/1").with(employee).with(csrf()))
                .andExpect(status().isForbidden());

        verify(teamService, never()).createTeam(any());
        verify(teamService, never()).updateTeam(anyLong(), any());
        verify(teamMemberService, never()).addMember(any());
        verify(teamMemberService, never()).removeMember(anyLong());
    }
}
