package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.entity.Role;
import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.repository.MeetingRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.security.JwtUtils;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:meetingattendeeaudb;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwtSecret=SecretKeyToGenJWTsForMeetingTaskPlannerApplication2026",
        "app.jwtExpirationMs=3600000"
})
@AutoConfigureMockMvc
class MeetingAttendeeAuthorizationIntegrationTest {
    private static final Long PROJECT_MANAGER_ID = 26L;
    private static final String PROJECT_MANAGER_EMAIL = "pm@example.test";

    @Autowired MockMvc mockMvc;
    @Autowired JwtUtils jwtUtils;
    @MockBean UserRepository userRepository;
    @MockBean MeetingRepository meetingRepository;

    private Cookie projectManagerJwtCookie;

    @BeforeEach
    void prepareAuthenticatedProjectManager() {
        User projectManager = new User();
        projectManager.setId(PROJECT_MANAGER_ID);
        projectManager.setName("Project Manager");
        projectManager.setEmail(PROJECT_MANAGER_EMAIL);
        projectManager.setPassword("encoded-password");
        projectManager.setRole(Role.PROJECT_MANAGER);
        when(userRepository.findByEmail(PROJECT_MANAGER_EMAIL)).thenReturn(Optional.of(projectManager));

        UserDetails details = org.springframework.security.core.userdetails.User
                .withUsername(PROJECT_MANAGER_EMAIL)
                .password("encoded-password")
                .roles(Role.PROJECT_MANAGER.name())
                .build();
        String token = jwtUtils.generateToken(details, PROJECT_MANAGER_ID, Role.PROJECT_MANAGER.name());
        projectManagerJwtCookie = new Cookie("JWT_TOKEN", token);

        when(meetingRepository.findByAttendeeId(eq(PROJECT_MANAGER_ID), any()))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 100), 0));
    }

    @Test
    void projectManagerCanReadTheirOwnMeetingsUsingTheJwtCookie() throws Exception {
        mockMvc.perform(get("/api/meetings/attendee/26")
                        .param("page", "0")
                        .param("size", "100")
                        .cookie(projectManagerJwtCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(meetingRepository).findByAttendeeId(eq(PROJECT_MANAGER_ID), any());
    }

    @Test
    void projectManagerCanReadTheirOwnMeetingsUsingLegacyJwtCookie() throws Exception {
        mockMvc.perform(get("/api/meetings/attendee/26")
                        .param("page", "0")
                        .param("size", "100")
                        .cookie(new Cookie("JWT", projectManagerJwtCookie.getValue())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void projectManagerRequestSkipsInvalidLegacyJwtBeforeValidCanonicalCookie() throws Exception {
        mockMvc.perform(get("/api/meetings/attendee/26")
                        .param("page", "0")
                        .param("size", "100")
                        .cookie(new Cookie("JWT", "invalid-token"), projectManagerJwtCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void logoutClearsBothAccessTokenCookieNamesAtRootPath() throws Exception {
        var response = mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();

        var setCookies = response.getHeaders("Set-Cookie");
        assertTrue(setCookies.stream().anyMatch(value ->
                value.startsWith("JWT_TOKEN=; Path=/") && value.contains("Max-Age=0")));
        assertTrue(setCookies.stream().anyMatch(value ->
                value.startsWith("JWT=; Path=/") && value.contains("Max-Age=0")));
    }

    @Test
    void projectManagerCannotReadAnotherUsersMeetings() throws Exception {
        mockMvc.perform(get("/api/meetings/attendee/27")
                        .param("page", "0")
                        .param("size", "100")
                        .cookie(projectManagerJwtCookie))
                .andExpect(status().isForbidden());

        verify(meetingRepository, never()).findByAttendeeId(eq(27L), any());
    }

    @Test
    void projectManagerDoesNotGainMeetingWriteAccess() throws Exception {
        mockMvc.perform(post("/api/meetings")
                        .cookie(projectManagerJwtCookie)
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }
}
