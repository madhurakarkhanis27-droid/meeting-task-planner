package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.controller.MeetingController;
import com.meetingtaskpanner_backend.dto.MeetingResponseDTO;
import com.meetingtaskpanner_backend.dto.MeetingRequestDTO;
import com.meetingtaskpanner_backend.entity.MeetingStatus;
import com.meetingtaskpanner_backend.service.MeetingService;
import com.meetingtaskpanner_backend.service.ReportService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MeetingController.class)
@AutoConfigureMockMvc(addFilters = false)
public class MeetingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MeetingService meetingService;

    @MockBean
    private ReportService reportService;

    @Test
    @WithMockUser
    public void getMeetingById_ShouldReturnMeeting() throws Exception {
        MeetingResponseDTO meeting = new MeetingResponseDTO();
        meeting.setId(1L);
        meeting.setTitle("Test Meeting");
        meeting.setStatus(MeetingStatus.PLANNED);

        when(meetingService.getMeetingById(anyLong())).thenReturn(meeting);

        mockMvc.perform(get("/api/meetings/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Test Meeting"))
                .andExpect(jsonPath("$.status").value("PLANNED"));
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    public void createMeeting_ShouldReturnCreatedMeeting() throws Exception {
        MeetingRequestDTO request = new MeetingRequestDTO();
        request.setTitle("New Meeting");
        
        MeetingResponseDTO response = new MeetingResponseDTO();
        response.setId(2L);
        response.setTitle("New Meeting");
        response.setStatus(MeetingStatus.PLANNED);

        when(meetingService.createMeeting(any(MeetingRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/api/meetings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.title").value("New Meeting"));
    }
}
