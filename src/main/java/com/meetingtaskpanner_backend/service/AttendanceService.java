package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.AttendanceDTO;
import com.meetingtaskpanner_backend.entity.Attendance;
import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.entity.Employee;
import com.meetingtaskpanner_backend.entity.MeetingParticipant;
import com.meetingtaskpanner_backend.entity.MeetingStatus;
import com.meetingtaskpanner_backend.exception.MeetingValidationException;
import com.meetingtaskpanner_backend.repository.AttendanceRepository;
import com.meetingtaskpanner_backend.repository.EmployeeRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.repository.MeetingParticipantRepository;
import com.meetingtaskpanner_backend.repository.MeetingRepository;
import com.meetingtaskpanner_backend.util.SecurityUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AttendanceService {
    private static final Set<String> VALID_ATTENDANCE_STATUSES = Set.of("PRESENT", "ABSENT", "UNMARKED");

    private final AttendanceRepository attendanceRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;
    private final MeetingRepository meetingRepository;
    private final SecurityUtils securityUtils;

    public AttendanceService(AttendanceRepository attendanceRepository, UserRepository userRepository, 
                            EmployeeRepository employeeRepository, MeetingParticipantRepository meetingParticipantRepository,
                            MeetingRepository meetingRepository, SecurityUtils securityUtils) {
        this.attendanceRepository = attendanceRepository;
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.meetingParticipantRepository = meetingParticipantRepository;
        this.meetingRepository = meetingRepository;
        this.securityUtils = securityUtils;
    }

    @Transactional
    public List<AttendanceDTO> updateAttendance(Long meetingId, List<AttendanceDTO> records) {
        var meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new IllegalArgumentException("Meeting not found with id: " + meetingId));

        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        if (!securityUtils.isCollector() && !meeting.getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("Unauthorized: You are not the organizer of this meeting");
        }

        if (meeting.getStatus() != MeetingStatus.ONGOING) {
            throw new MeetingValidationException("Attendance can be marked only after the meeting has started.");
        }

        if (records == null) return Collections.emptyList();
        
        return records.stream().map(record -> {
            Long userId = record.getUserId();
            String status = record.getStatus() != null ? record.getStatus().trim().toUpperCase() : null;
            
            if (userId == null || status == null) {
                return null;
            }

            if (!VALID_ATTENDANCE_STATUSES.contains(status)) {
                throw new MeetingValidationException("Invalid attendance status for user " + userId);
            }

            if ("UNMARKED".equals(status)) {
                attendanceRepository.findByMeetingIdAndUserId(meetingId, userId)
                        .ifPresent(attendanceRepository::delete);
                return buildAttendanceDTO(userId, null);
            }

            boolean present = status.equals("PRESENT");
            String arrivalTime = record.getArrivalTime();

            Attendance attendance = attendanceRepository.findByMeetingIdAndUserId(meetingId, userId)
                    .orElse(new Attendance());
            
            attendance.setMeetingId(meetingId);
            attendance.setUserId(userId);
            attendance.setPresent(present);
            attendance.setArrivalTime(arrivalTime);

            Attendance saved = attendanceRepository.save(attendance);
            return buildAttendanceDTO(userId, saved);
        })
        .filter(java.util.Objects::nonNull)
        .collect(Collectors.toList());
    }

    public List<AttendanceDTO> getAttendanceByMeeting(Long meetingId) {
        List<MeetingParticipant> participants = meetingParticipantRepository.findByMeetingId(meetingId);
        List<Attendance> attendanceRecords = attendanceRepository.findByMeetingId(meetingId);

        if (participants.isEmpty()) {
            return attendanceRecords.stream()
                    .map(this::mapToDTO)
                    .collect(Collectors.toList());
        }

        Map<Long, Attendance> attendanceByUserId = attendanceRecords.stream()
                .filter(attendance -> attendance.getUserId() != null)
                .collect(Collectors.toMap(
                        Attendance::getUserId,
                        attendance -> attendance,
                        (existing, replacement) -> replacement,
                        LinkedHashMap::new
                ));

        Set<Long> orderedUserIds = participants.stream()
                .map(MeetingParticipant::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        orderedUserIds.addAll(attendanceByUserId.keySet());

        List<Long> userIds = new ArrayList<>(orderedUserIds);
        Map<Long, User> usersById = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));
        Map<Long, String> departmentsByUserId = employeeRepository.findByUserIdIn(userIds).stream()
                .filter(employee -> employee.getUserId() != null)
                .collect(Collectors.toMap(
                        Employee::getUserId,
                        employee -> employee.getDepartmentName() != null ? employee.getDepartmentName() : "N/A",
                        (existing, replacement) -> existing,
                        LinkedHashMap::new
                ));

        return userIds.stream()
                .map(userId -> {
                    Attendance attendance = attendanceByUserId.get(userId);
                    User user = usersById.get(userId);

                    return new AttendanceDTO(
                            userId,
                            user != null ? user.getName() : "Unknown",
                            departmentsByUserId.getOrDefault(userId, "N/A"),
                            resolveAttendanceStatus(attendance),
                            attendance != null && attendance.getArrivalTime() != null ? attendance.getArrivalTime() : ""
                    );
                })
                .collect(Collectors.toList());
    }

    private AttendanceDTO mapToDTO(Attendance attendance) {
        return buildAttendanceDTO(attendance.getUserId(), attendance);
    }

    private AttendanceDTO buildAttendanceDTO(Long userId, Attendance attendance) {
        User user = userRepository.findById(userId).orElse(null);
        String department = "N/A";
        String userName = "Unknown";
        if (user != null) {
            userName = user.getName();
            department = employeeRepository.findByUserId(userId)
                    .map(Employee::getDepartmentName)
                    .orElse("N/A");
        }
        
        return new AttendanceDTO(
            userId,
            userName,
            department,
            resolveAttendanceStatus(attendance),
            attendance != null && attendance.getArrivalTime() != null ? attendance.getArrivalTime() : ""
        );
    }

    private String resolveAttendanceStatus(Attendance attendance) {
        if (attendance == null) {
            return "UNMARKED";
        }

        return attendance.isPresent() ? "PRESENT" : "ABSENT";
    }
}
