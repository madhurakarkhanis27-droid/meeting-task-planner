package com.meetingtaskpanner_backend;

import com.meetingtaskpanner_backend.dto.AttendanceDTO;
import com.meetingtaskpanner_backend.entity.Attendance;
import com.meetingtaskpanner_backend.entity.Department;
import com.meetingtaskpanner_backend.entity.Employee;
import com.meetingtaskpanner_backend.entity.Meeting;
import com.meetingtaskpanner_backend.entity.MeetingParticipant;
import com.meetingtaskpanner_backend.entity.MeetingStatus;
import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.repository.AttendanceRepository;
import com.meetingtaskpanner_backend.repository.EmployeeRepository;
import com.meetingtaskpanner_backend.repository.MeetingParticipantRepository;
import com.meetingtaskpanner_backend.repository.MeetingRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.service.AttendanceService;
import com.meetingtaskpanner_backend.util.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private MeetingParticipantRepository meetingParticipantRepository;

    @Mock
    private MeetingRepository meetingRepository;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private AttendanceService attendanceService;

    @Test
    void getAttendanceByMeeting_shouldIncludeSelectedParticipantsEvenWhenOnlySomeAreSaved() {
        Attendance savedAttendance = new Attendance();
        savedAttendance.setMeetingId(25L);
        savedAttendance.setUserId(101L);
        savedAttendance.setPresent(true);
        savedAttendance.setArrivalTime("10:00");

        when(meetingParticipantRepository.findByMeetingId(25L)).thenReturn(List.of(
                new MeetingParticipant(25L, 101L),
                new MeetingParticipant(25L, 102L)
        ));
        when(attendanceRepository.findByMeetingId(25L)).thenReturn(List.of(savedAttendance));
        when(userRepository.findAllById(List.of(101L, 102L))).thenReturn(List.of(
                buildUser(101L, "Asha"),
                buildUser(102L, "Ravi")
        ));
        when(employeeRepository.findByUserIdIn(List.of(101L, 102L))).thenReturn(List.of(
                buildEmployee(101L, "HR"),
                buildEmployee(102L, "IT")
        ));

        List<AttendanceDTO> records = attendanceService.getAttendanceByMeeting(25L);

        assertEquals(2, records.size());
        assertEquals(101L, records.get(0).getUserId());
        assertEquals("PRESENT", records.get(0).getStatus());
        assertEquals(102L, records.get(1).getUserId());
        assertEquals("UNMARKED", records.get(1).getStatus());
    }

    @Test
    void updateAttendance_shouldRemoveSavedRecordWhenUserIsSetBackToUnmarked() {
        Meeting meeting = new Meeting();
        meeting.setId(25L);
        meeting.setUserId(900L);
        meeting.setStatus(MeetingStatus.ONGOING);

        Attendance existingAttendance = new Attendance();
        existingAttendance.setMeetingId(25L);
        existingAttendance.setUserId(101L);
        existingAttendance.setPresent(true);
        existingAttendance.setArrivalTime("10:00");

        when(meetingRepository.findById(25L)).thenReturn(Optional.of(meeting));
        when(securityUtils.getCurrentUserId()).thenReturn(900L);
        when(securityUtils.isCollector()).thenReturn(false);
        when(attendanceRepository.findByMeetingIdAndUserId(25L, 101L)).thenReturn(Optional.of(existingAttendance));
        when(userRepository.findById(101L)).thenReturn(Optional.of(buildUser(101L, "Asha")));
        when(employeeRepository.findByUserId(101L)).thenReturn(Optional.of(buildEmployee(101L, "HR")));

        List<AttendanceDTO> records = attendanceService.updateAttendance(
                25L,
                List.of(new AttendanceDTO(101L, "Asha", "HR", "UNMARKED", ""))
        );

        verify(attendanceRepository).delete(existingAttendance);
        verify(attendanceRepository, never()).save(existingAttendance);
        assertEquals(1, records.size());
        assertEquals("UNMARKED", records.get(0).getStatus());
    }

    private User buildUser(Long id, String name) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(name.toLowerCase() + "@example.com");
        return user;
    }

    private Employee buildEmployee(Long userId, String departmentName) {
        Department department = new Department();
        department.setName(departmentName);

        Employee employee = new Employee();
        employee.setUserId(userId);
        employee.setDepartment(department);
        return employee;
    }
}
