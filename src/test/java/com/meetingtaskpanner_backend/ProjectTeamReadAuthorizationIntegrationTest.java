package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.entity.Project;
import com.meetingtaskpanner_backend.entity.ProjectTeam;
import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.repository.ProjectRepository;
import com.meetingtaskpanner_backend.repository.ProjectTeamRepository;
import com.meetingtaskpanner_backend.repository.TeamRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:projectteamreadauthdb;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwtSecret=SecretKeyToGenJWTsForMeetingTaskPlannerApplication2026"
})
@AutoConfigureMockMvc
class ProjectTeamReadAuthorizationIntegrationTest {
    @Autowired MockMvc mockMvc;
    @MockBean ProjectRepository projectRepository;
    @MockBean ProjectTeamRepository projectTeamRepository;
    @MockBean TeamRepository teamRepository;
    @MockBean UserRepository userRepository;

    @BeforeEach
    void setUpReadData() {
        Project project = new Project();
        project.setId(2L);
        when(projectRepository.findById(2L)).thenReturn(Optional.of(project));

        ProjectTeam first = new ProjectTeam();
        first.setProjectId(2L);
        first.setTeamId(5L);
        ProjectTeam second = new ProjectTeam();
        second.setProjectId(2L);
        second.setTeamId(8L);
        when(projectTeamRepository.findByProjectId(2L)).thenReturn(List.of(first, second));

        User employee = new User();
        employee.setId(17L);
        employee.setEmail("employee@example.test");
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(employee));
    }

    @Test
    void employeeReadsAllProjectTeamAssignmentsThroughRealService() throws Exception {
        mockMvc.perform(get("/api/project-teams/project/2")
                        .with(user("employee@example.test").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].teamId").value(5))
                .andExpect(jsonPath("$[1].teamId").value(8));

        verify(projectTeamRepository).findByProjectId(2L);
    }

    @Test
    void unauthenticatedRequestIsRejectedBeforeReadingAssignments() throws Exception {
        mockMvc.perform(get("/api/project-teams/project/2"))
                .andExpect(status().isUnauthorized());
    }
}
