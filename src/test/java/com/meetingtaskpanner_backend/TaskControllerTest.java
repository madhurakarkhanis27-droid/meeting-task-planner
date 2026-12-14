package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.dto.TaskDTO;
import com.meetingtaskpanner_backend.dto.UserSummaryDTO;
import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:tasktestdb;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwtSecret=SecretKeyToGenJWTsForMeetingTaskPlannerApplication2026"
})
@AutoConfigureMockMvc
class TaskControllerTest {

    private static final List<String> TASK_READ_ROLES = List.of(
            "HOD", "EMPLOYEE", "TEAM_LEAD", "PROJECT_MANAGER",
            "ORGANIZER", "COLLECTOR", "ADMIN");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TaskService taskService;

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void createTask_ReturnsCreatedTask() throws Exception {
        TaskDTO taskDTO = new TaskDTO();
        taskDTO.setId(1L);
        taskDTO.setTitle("Test Task");

        when(taskService.createTask(eq(1L), any(TaskDTO.class))).thenReturn(taskDTO);

        mockMvc.perform(post("/api/tasks/meeting/1")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\": \"Test Task\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Test Task"));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void getTaskById_ReturnsTask() throws Exception {
        TaskDTO taskDTO = new TaskDTO();
        taskDTO.setId(1L);
        taskDTO.setTitle("Test Task");

        when(taskService.getTaskById(1L)).thenReturn(taskDTO);

        mockMvc.perform(get("/api/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Test Task"));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void updateTaskStatus_ReturnsUpdatedTask() throws Exception {
        TaskDTO taskDTO = new TaskDTO();
        taskDTO.setId(1L);
        taskDTO.setStatus("COMPLETED");

        when(taskService.updateTaskStatus(eq(1L), eq("COMPLETED"))).thenReturn(taskDTO);

        mockMvc.perform(patch("/api/tasks/1/status")
                .with(csrf())
                .param("status", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void allAuthenticatedRolesIncludingHodCanReadProjectTasksAndAssignees() throws Exception {
        TaskDTO taskDTO = new TaskDTO();
        taskDTO.setId(9L);
        taskDTO.setTitle("Prepare report");
        taskDTO.setAssignedUsers(List.of(new UserSummaryDTO(27L, "Asha Rao", "asha@example.com")));
        when(taskService.getTasksByProject(2L)).thenReturn(List.of(taskDTO));

        for (String role : TASK_READ_ROLES) {
            mockMvc.perform(get("/api/tasks/project/2")
                    .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                            .user("reader").roles(role)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].title").value("Prepare report"))
                    .andExpect(jsonPath("$.data[0].assignedUsers[0].name").value("Asha Rao"));
        }
    }

    @Test
    void allAuthenticatedRolesCanReadCompanyTasksAndAssigneeNames() throws Exception {
        TaskDTO taskDTO = new TaskDTO();
        taskDTO.setId(9L);
        taskDTO.setTitle("Prepare report");
        taskDTO.setAssignedUsers(List.of(new UserSummaryDTO(27L, "Asha Rao", "asha@example.com")));
        PagedResponseDTO<TaskDTO> page = new PagedResponseDTO<>(List.of(taskDTO), 0, 10, 1, 1, true, true, false);
        when(taskService.getAllTasks(any(), any(), any(), any(), eq(0), eq(10))).thenReturn(page);

        for (String role : TASK_READ_ROLES) {
            mockMvc.perform(get("/api/tasks").with(
                            org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                    .user("reader").roles(role)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.content[0].assignedUsers[0].name").value("Asha Rao"));
        }
    }

    @Test
    void unauthenticatedUsersCannotReadProjectOrCompanyTasks() throws Exception {
        mockMvc.perform(get("/api/tasks/project/2")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/tasks")).andExpect(status().isUnauthorized());
        verifyNoInteractions(taskService);
    }

    @Test
    void hodCannotCreateUpdateChangeOrDeleteTasks() throws Exception {
        var hod = org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                .user("hod").roles("HOD");

        mockMvc.perform(post("/api/tasks/project/2")
                        .with(hod).with(csrf()).header("X-XSRF-TOKEN", "test-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Task\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/tasks/9").with(hod).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Task\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/tasks/9/status").with(hod).with(csrf())
                        .param("status", "COMPLETED"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/tasks/9").with(hod).with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(taskService);
    }
}

