package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.MeetingRequestDTO;
import com.meetingtaskpanner_backend.exception.MeetingValidationException;
import com.meetingtaskpanner_backend.exception.ResourceNotFoundException;
import com.meetingtaskpanner_backend.dto.MeetingResponseDTO;
import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.dto.UserSummaryDTO;
import com.meetingtaskpanner_backend.entity.Meeting;
import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.entity.Employee;
import com.meetingtaskpanner_backend.entity.Attendance;
import com.meetingtaskpanner_backend.entity.Task;
import com.meetingtaskpanner_backend.entity.MeetingStatus;
import com.meetingtaskpanner_backend.entity.MeetingMode;
import com.meetingtaskpanner_backend.entity.MeetingParticipant;
import com.meetingtaskpanner_backend.repository.EmployeeRepository;
import com.meetingtaskpanner_backend.repository.MeetingRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.repository.AttendanceRepository;
import com.meetingtaskpanner_backend.repository.TaskRepository;
import com.meetingtaskpanner_backend.repository.MeetingNoteRepository;
import com.meetingtaskpanner_backend.repository.AttachmentRepository;
import com.meetingtaskpanner_backend.repository.MeetingParticipantRepository;
import com.meetingtaskpanner_backend.repository.TaskAssignedUserRepository;
import com.meetingtaskpanner_backend.util.PageMapper;
import com.meetingtaskpanner_backend.util.PaginationUtils;
import com.meetingtaskpanner_backend.util.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final TaskRepository taskRepository;
    private final MeetingNoteRepository meetingNoteRepository;
    private final AttachmentRepository attachmentRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;
    private final TaskAssignedUserRepository taskAssignedUserRepository;
    private final DepartmentService departmentService;
    private final NotificationService notificationService;
    private final SecurityUtils securityUtils;

    public MeetingService(MeetingRepository meetingRepository, UserRepository userRepository, 
                         EmployeeRepository employeeRepository, AttendanceRepository attendanceRepository,
                         TaskRepository taskRepository, MeetingNoteRepository meetingNoteRepository,
                         AttachmentRepository attachmentRepository, 
                         MeetingParticipantRepository meetingParticipantRepository,
                         TaskAssignedUserRepository taskAssignedUserRepository,
                         DepartmentService departmentService,
                         NotificationService notificationService,
                         SecurityUtils securityUtils) {
        this.meetingRepository = meetingRepository;
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.taskRepository = taskRepository;
        this.meetingNoteRepository = meetingNoteRepository;
        this.attachmentRepository = attachmentRepository;
        this.meetingParticipantRepository = meetingParticipantRepository;
        this.taskAssignedUserRepository = taskAssignedUserRepository;
        this.departmentService = departmentService;
        this.notificationService = notificationService;
        this.securityUtils = securityUtils;
    }

    @Transactional
    public void deleteMeeting(Long id) {
        Meeting meeting = meetingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting not found with id: " + id));
        
        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        if (!securityUtils.isCollector() && !meeting.getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("Unauthorized: You are not the organizer of this meeting");
        }

        List<Task> tasks = taskRepository.findByMeetingId(id);
        List<Long> taskIds = tasks.stream().map(Task::getId).collect(Collectors.toList());

        if (!taskIds.isEmpty()) {
            taskAssignedUserRepository.deleteByTaskIdIn(taskIds);
        }
        
        for (Long taskId : taskIds) {
            attachmentRepository.deleteByTaskId(taskId);
        }
        
        attachmentRepository.deleteByMeetingId(id);
        attendanceRepository.deleteByMeetingId(id);
        taskRepository.unlinkNotesByMeetingId(id);
        meetingNoteRepository.deleteByMeetingId(id);
        taskRepository.softDeleteByMeetingId(id);
        meetingParticipantRepository.deleteByMeetingId(id);
        meetingRepository.delete(meeting);
    }

    @Transactional
    public MeetingResponseDTO createMeeting(MeetingRequestDTO request) {
        validateMeetingSchedule(request);
        List<Long> attendeeIds = resolveAttendeeIds(request.getAttendeeIds());
        validateAttendeeAvailability(request, attendeeIds, null);

        Meeting meeting = new Meeting();
        mapRequestToEntity(request, meeting);
        
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId != null) {
            meeting.setUserId(currentUserId);
        }
        
        Meeting savedMeeting = meetingRepository.save(meeting);

        if (!attendeeIds.isEmpty()) {
            List<MeetingParticipant> participants = attendeeIds.stream()
                    .map(userId -> new MeetingParticipant(savedMeeting.getId(), userId))
                    .collect(Collectors.toList());
            meetingParticipantRepository.saveAll(participants);

            notificationService.notifyMeetingScheduled(
                savedMeeting.getId(),
                attendeeIds, 
                savedMeeting.getTitle(), 
                savedMeeting.getMeetingDate(), 
                savedMeeting.getStartTime()
            );
        }

        return mapEntityToResponse(savedMeeting);
    }

    @Transactional
    public MeetingResponseDTO updateMeeting(Long id, MeetingRequestDTO request) {
        Meeting meeting = meetingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting not found with id: " + id));

        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        if (!securityUtils.isCollector() && !meeting.getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("Unauthorized: You are not the organizer of this meeting");
        }

        validateMeetingSchedule(request);
        List<Long> attendeeIds = resolveAttendeeIds(request.getAttendeeIds());
        validateAttendeeAvailability(request, attendeeIds, id);

        mapRequestToEntity(request, meeting);
        Meeting updatedMeeting = meetingRepository.save(meeting);

        meetingParticipantRepository.deleteByMeetingId(id);
        if (!attendeeIds.isEmpty()) {
            List<MeetingParticipant> participants = attendeeIds.stream()
                    .map(userId -> new MeetingParticipant(id, userId))
                    .collect(Collectors.toList());
            meetingParticipantRepository.saveAll(participants);
        }

        return mapEntityToResponse(updatedMeeting);
    }

    @Transactional
    public MeetingResponseDTO updateMeetingStatus(Long id, String status) {
        Meeting meeting = meetingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting not found with id: " + id));

        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        if (!securityUtils.isCollector() && !meeting.getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("Unauthorized: You are not the organizer of this meeting");
        }

        MeetingStatus requestedStatus;
        try {
            requestedStatus = MeetingStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new MeetingValidationException("Invalid meeting status: " + status);
        }

        validateStatusTransition(meeting, requestedStatus);

        meeting.setStatus(requestedStatus);
        Meeting updatedMeeting = meetingRepository.save(meeting);
        return mapEntityToResponse(updatedMeeting);
    }

    private void validateStatusTransition(Meeting meeting, MeetingStatus requestedStatus) {
        if (requestedStatus == MeetingStatus.ONGOING) {
            ensureStartWindowIsOpen(meeting);
            if (meeting.getStatus() == MeetingStatus.COMPLETED || meeting.getStatus() == MeetingStatus.CANCELLED) {
                throw new MeetingValidationException("This meeting can no longer be started.");
            }
            return;
        }

        if (requestedStatus == MeetingStatus.COMPLETED) {
            if (meeting.getStatus() != MeetingStatus.ONGOING) {
                throw new MeetingValidationException("Finalize the meeting only after it has been started.");
            }
            if (!hasAllAttendanceMarked(meeting.getId())) {
                throw new MeetingValidationException("Mark attendance for all participants before finalizing the meeting.");
            }
            if (!hasMeetingNotes(meeting.getId())) {
                throw new MeetingValidationException("Add meeting notes before finalizing the meeting.");
            }
            if (!hasAllocatedTasks(meeting.getId())) {
                throw new MeetingValidationException("Assign tasks to employees before finalizing the meeting.");
            }
        }
    }

    private void ensureStartWindowIsOpen(Meeting meeting) {
        LocalDateTime scheduledStart = getScheduledStartDateTime(meeting);
        LocalDateTime earliestAllowedStart = scheduledStart.minusMinutes(10);
        if (LocalDateTime.now(ZoneId.of("Asia/Kolkata")).isBefore(earliestAllowedStart)) {
            throw new MeetingValidationException("The meeting can be started only within 10 minutes before the scheduled time.");
        }
    }

    private LocalDateTime getScheduledStartDateTime(Meeting meeting) {
        if (meeting.getMeetingDate() == null || meeting.getStartTime() == null) {
            throw new MeetingValidationException("Meeting schedule is incomplete.");
        }
        return meeting.getMeetingDate().atTime(meeting.getStartTime());
    }

    private boolean hasAllAttendanceMarked(Long meetingId) {
        int participantCount = meetingParticipantRepository.findByMeetingId(meetingId).size();
        if (participantCount == 0) {
            return false;
        }
        return attendanceRepository.findByMeetingId(meetingId).size() >= participantCount;
    }

    private boolean hasMeetingNotes(Long meetingId) {
        return !meetingNoteRepository.findByMeetingId(meetingId).isEmpty();
    }

    private boolean hasAllocatedTasks(Long meetingId) {
        List<Task> tasks = taskRepository.findByMeetingId(meetingId);
        if (tasks.isEmpty()) {
            return false;
        }
        return tasks.stream().allMatch(task -> !taskAssignedUserRepository.findByTaskId(task.getId()).isEmpty());
    }

    public MeetingResponseDTO getMeetingById(Long id) {
        Meeting meeting = meetingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting not found with id: " + id));
        return mapEntityToResponse(meeting);
    }

    public PagedResponseDTO<MeetingResponseDTO> getAllMeetings(String search, String status, String department, LocalDate date, Long attendeeId, int page, int size) {
        MeetingStatus requestedStatus = null;
        if (status != null && !status.isBlank()) {
            try {
                requestedStatus = MeetingStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new MeetingValidationException("Invalid meeting status: " + status);
            }
        }

        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        String normalizedDept = (department != null && !department.isBlank()) ? department.trim() : null;

        org.springframework.data.domain.Pageable pageable = PaginationUtils.createPageable(page, size);

        Page<Meeting> meetingPage = meetingRepository.findAllWithFilters(
                normalizedSearch, requestedStatus, normalizedDept, date, attendeeId, pageable
        );

        List<MeetingResponseDTO> dtos = mapEntitiesToResponses(meetingPage.getContent());
        return PageMapper.toPagedResponse(new PageImpl<>(dtos, pageable, meetingPage.getTotalElements()));
    }

    public List<MeetingResponseDTO> getMeetingsByAttendee(Long userId) {
        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        if (!securityUtils.isAdminOrCollector() && !userId.equals(currentUserId)) {
            throw new AccessDeniedException("Unauthorized: You can only view your own meetings");
        }

        List<Long> meetingIds = meetingParticipantRepository.findByUserId(userId).stream()
                .map(MeetingParticipant::getMeetingId)
                .collect(Collectors.toList());
        
        if (meetingIds.isEmpty()) return List.of();
        
        List<Meeting> meetings = meetingRepository.findAllById(meetingIds);
        return mapEntitiesToResponses(meetings);
    }

    public PagedResponseDTO<MeetingResponseDTO> getMeetingsByAttendee(Long userId, int page, int size) {
        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        if (!securityUtils.isAdminOrCollector() && !userId.equals(currentUserId)) {
            throw new AccessDeniedException("Unauthorized: You can only view your own meetings");
        }

        org.springframework.data.domain.Pageable pageable = PaginationUtils.createPageable(page, size);
        Page<Meeting> meetingPage = meetingRepository.findByAttendeeId(userId, pageable);
        List<MeetingResponseDTO> dtos = mapEntitiesToResponses(meetingPage.getContent());
        return PageMapper.toPagedResponse(new PageImpl<>(dtos, pageable, meetingPage.getTotalElements()));
    }


    /**
     * Optimized mapping to prevent N+1 queries by fetching all related data in bulk.
     */
    private List<MeetingResponseDTO> mapEntitiesToResponses(List<Meeting> meetings) {
        if (meetings.isEmpty()) return List.of();

        List<Long> meetingIds = meetings.stream().map(Meeting::getId).collect(Collectors.toList());

        // 1. Bulk fetch Participant-User mappings
        Map<Long, List<Long>> meetingToUserIds = meetingParticipantRepository.findByMeetingIdIn(meetingIds).stream()
                .collect(Collectors.groupingBy(MeetingParticipant::getMeetingId, 
                        Collectors.mapping(MeetingParticipant::getUserId, Collectors.toList())));

        // 2. Bulk fetch Attendance counts (only present ones)
        Map<Long, Long> attendanceCounts = attendanceRepository.findByMeetingIdIn(meetingIds).stream()
                .filter(Attendance::isPresent)
                .collect(Collectors.groupingBy(Attendance::getMeetingId, Collectors.counting()));

        // 3. Bulk fetch Task counts
        Map<Long, Long> taskCounts = taskRepository.findByMeetingIdIn(meetingIds).stream()
                .collect(Collectors.groupingBy(Task::getMeetingId, Collectors.counting()));

        // 4. Bulk fetch User details for all unique attendees
        Set<Long> allUserIds = meetingToUserIds.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toSet());
        
        Map<Long, UserSummaryDTO> userMap = new HashMap<>();
        if (!allUserIds.isEmpty()) {
            List<User> users = userRepository.findAllById(allUserIds);
            Map<Long, String> userToDept = buildUserDepartmentMap(allUserIds);
            
            for (User user : users) {
                userMap.put(user.getId(), new UserSummaryDTO(
                        user.getId(), 
                        user.getName(), 
                        user.getEmail(),
                        userToDept.get(user.getId()), 
                        "ROLE_" + user.getRole().name()
                ));
            }
        }

        // 5. Map everything together
        return meetings.stream().map(meeting -> {
            MeetingResponseDTO dto = mapBasicEntityToDTO(meeting);
            
            dto.setAttendanceCount(attendanceCounts.getOrDefault(meeting.getId(), 0L));
            dto.setTasksCount(taskCounts.getOrDefault(meeting.getId(), 0L).intValue());
            
            List<Long> userIds = meetingToUserIds.getOrDefault(meeting.getId(), List.of());
            List<UserSummaryDTO> attendees = userIds.stream()
                    .map(userMap::get)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            dto.setAttendees(attendees);
            
            return dto;
        }).collect(Collectors.toList());
    }

    private MeetingResponseDTO mapBasicEntityToDTO(Meeting meeting) {
        MeetingResponseDTO response = new MeetingResponseDTO();
        response.setId(meeting.getId());
        response.setTitle(meeting.getTitle());
        response.setMeetingDate(meeting.getMeetingDate());
        response.setStartTime(meeting.getStartTime());
        response.setEndTime(meeting.getEndTime());
        response.setDurationMinutes(meeting.getDurationMinutes());
        response.setMode(meeting.getMode());
        response.setVirtual(meeting.isVirtual());
        response.setVenue(meeting.getVenue());
        response.setMeetingLink(meeting.getMeetingLink());
        response.setStatus(meeting.getStatus());
        response.setDepartment(meeting.getDepartmentName());
        response.setAgenda(meeting.getAgenda());
        response.setPreviousMeetingId(meeting.getPreviousMeetingId());
        response.setUserId(meeting.getUserId());
        response.setCreatedBy(meeting.getCreatedBy());
        response.setUpdatedBy(meeting.getUpdatedBy());
        response.setCreatedAt(meeting.getCreatedAt());
        response.setUpdatedAt(meeting.getUpdatedAt());
        return response;
    }

    private MeetingResponseDTO mapEntityToResponse(Meeting meeting) {
        return mapEntitiesToResponses(Collections.singletonList(meeting)).get(0);
    }

    public List<UserSummaryDTO> getMeetingEmployees(Long meetingId) {
        List<Long> attendeeIds = meetingParticipantRepository.findByMeetingId(meetingId).stream()
                .map(MeetingParticipant::getUserId)
                .collect(Collectors.toList());

        if (attendeeIds.isEmpty()) return List.of();

        return userRepository.findAllById(attendeeIds).stream()
                .map(user -> {
                    String dept = employeeRepository.findByUserId(user.getId())
                            .map(Employee::getDepartmentName)
                            .orElse(null);
                    return new UserSummaryDTO(user.getId(), user.getName(), user.getEmail(), dept, "ROLE_" + user.getRole().name());
                })
                .collect(Collectors.toList());
    }

    public List<UserSummaryDTO> getAllUsersSummary() {
        List<User> users = userRepository.findAll();
        List<Long> userIds = users.stream().map(User::getId).collect(Collectors.toList());
        Map<Long, String> userToDept = buildUserDepartmentMap(userIds);

        return users.stream()
                .map(user -> new UserSummaryDTO(user.getId(), user.getName(), user.getEmail(), userToDept.get(user.getId()), "ROLE_" + user.getRole().name()))
                .collect(Collectors.toList());
    }

    public PagedResponseDTO<UserSummaryDTO> getAllUsersSummary(int page, int size) {
        org.springframework.data.domain.Pageable pageable = PaginationUtils.createPageable(page, size, "id", Sort.Direction.ASC);
        Page<User> userPage = userRepository.findAll(pageable);
        List<Long> userIds = userPage.getContent().stream().map(User::getId).collect(Collectors.toList());
        Map<Long, String> userToDept = buildUserDepartmentMap(userIds);

        List<UserSummaryDTO> dtos = userPage.getContent().stream()
                .map(user -> new UserSummaryDTO(user.getId(), user.getName(), user.getEmail(), userToDept.get(user.getId()), "ROLE_" + user.getRole().name()))
                .collect(Collectors.toList());

        return PageMapper.toPagedResponse(new PageImpl<>(dtos, pageable, userPage.getTotalElements()));
    }

    public List<UserSummaryDTO> getUsersSummaryByDepartment(String department) {
        List<Employee> employees = employeeRepository.findByDepartment_NameIgnoreCase(department);
        List<Long> userIds = employees.stream().map(Employee::getUserId).collect(Collectors.toList());
        Map<Long, User> userMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return employees.stream()
                .map(employee -> {
                    User user = userMap.get(employee.getUserId());
                    return new UserSummaryDTO(
                            employee.getUserId(),
                            user != null ? user.getName() : "Unknown",
                            user != null ? user.getEmail() : null,
                            employee.getDepartmentName(),
                            user != null ? "ROLE_" + user.getRole().name() : null
                    );
                })
                .collect(Collectors.toList());
    }

    public PagedResponseDTO<UserSummaryDTO> getUsersSummaryByDepartment(String department, int page, int size) {
        org.springframework.data.domain.Pageable pageable = PaginationUtils.createPageable(page, size, "id", Sort.Direction.ASC);
        Page<Employee> employeePage = employeeRepository.findByDepartment_NameIgnoreCase(department, pageable);
        List<Long> userIds = employeePage.getContent().stream().map(Employee::getUserId).collect(Collectors.toList());
        Map<Long, User> userMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        List<UserSummaryDTO> dtos = employeePage.getContent().stream()
                .map(employee -> {
                    User user = userMap.get(employee.getUserId());
                    return new UserSummaryDTO(
                            employee.getUserId(),
                            user != null ? user.getName() : "Unknown",
                            user != null ? user.getEmail() : null,
                            employee.getDepartmentName(),
                            user != null ? "ROLE_" + user.getRole().name() : null
                    );
                })
                .collect(Collectors.toList());

        return PageMapper.toPagedResponse(new PageImpl<>(dtos, pageable, employeePage.getTotalElements()));
    }

    private void validateMeetingSchedule(MeetingRequestDTO request) {
        if (request.getMeetingDate() == null || request.getStartTime() == null) return;

        LocalDateTime scheduledDateTime = LocalDateTime.of(request.getMeetingDate(), request.getStartTime());
        if (scheduledDateTime.isBefore(LocalDateTime.now(ZoneId.of("Asia/Kolkata")))) {
            throw new MeetingValidationException("Cannot schedule meeting in the past.");
        }
    }

    private void validateAttendeeAvailability(MeetingRequestDTO request, List<Long> attendeeIds, Long excludeMeetingId) {
        if (attendeeIds == null || attendeeIds.isEmpty() || request.getMeetingDate() == null || request.getStartTime() == null) return;

        LocalTime startTime = request.getStartTime();
        LocalTime endTime = request.getEndTime();
        if (endTime == null && request.getDurationMinutes() != null) {
            endTime = startTime.plusMinutes(request.getDurationMinutes());
        }
        if (endTime == null) return;

        List<String> conflictingNames = new ArrayList<>();
        // Use bulk fetch for participant check
        List<MeetingParticipant> participants = meetingParticipantRepository.findByUserIdIn(attendeeIds);
        Map<Long, List<Long>> userToMeetingIds = participants.stream()
                .collect(Collectors.groupingBy(MeetingParticipant::getUserId, 
                        Collectors.mapping(MeetingParticipant::getMeetingId, Collectors.toList())));

        Set<Long> allMeetingIds = participants.stream().map(MeetingParticipant::getMeetingId).collect(Collectors.toSet());
        Map<Long, Meeting> meetingMap = meetingRepository.findAllById(allMeetingIds).stream()
                .collect(Collectors.toMap(Meeting::getId, m -> m));

        for (Long attendeeId : attendeeIds) {
            List<Long> mIds = userToMeetingIds.getOrDefault(attendeeId, List.of());
            for (Long mId : mIds) {
                Meeting meeting = meetingMap.get(mId);
                if (meeting == null || (excludeMeetingId != null && excludeMeetingId.equals(meeting.getId()))) continue;
                if (meeting.getStatus() == MeetingStatus.CANCELLED || !request.getMeetingDate().equals(meeting.getMeetingDate())) continue;
                
                LocalTime existingStart = meeting.getStartTime();
                LocalTime existingEnd = meeting.getEndTime();
                if (existingStart == null || existingEnd == null) continue;
                
                if (startTime.isBefore(existingEnd) && endTime.isAfter(existingStart)) {
                    String name = userRepository.findById(attendeeId).map(User::getName).orElse("User " + attendeeId);
                    conflictingNames.add(name);
                    break;
                }
            }
        }

        if (!conflictingNames.isEmpty()) {
            throw new MeetingValidationException("Employee already scheduled in another meeting: " + String.join(", ", conflictingNames));
        }
    }

    private void mapRequestToEntity(MeetingRequestDTO request, Meeting meeting) {
        meeting.setTitle(request.getTitle());
        meeting.setMeetingDate(request.getMeetingDate());
        meeting.setStartTime(request.getStartTime());
        meeting.setEndTime(request.getEndTime() != null ? request.getEndTime() : 
            (request.getStartTime() != null && request.getDurationMinutes() != null ? 
                request.getStartTime().plusMinutes(request.getDurationMinutes()) : null));
        meeting.setDurationMinutes(request.getDurationMinutes());
        MeetingMode mode = request.getMode() != null ? request.getMode() : MeetingMode.OFFLINE;
        meeting.setMode(mode);
        meeting.setVirtual(request.getIsVirtual() != null ? request.getIsVirtual() : (mode == MeetingMode.ONLINE));
        if (mode == MeetingMode.ONLINE) {
            meeting.setMeetingLink(request.getMeetingLink());
            meeting.setVenue(null);
        } else {
            meeting.setVenue(request.getVenue());
            meeting.setMeetingLink(null);
        }
        meeting.setStatus(request.getStatus() != null ? request.getStatus() : MeetingStatus.PLANNED);
        meeting.setDepartment(departmentService.orCreateRequiredDepartment(request.getDepartment()));
        meeting.setAgenda(request.getAgenda());
        meeting.setPreviousMeetingId(request.getPreviousMeetingId());
    }

    private List<Long> resolveAttendeeIds(List<Long> attendeeIds) {
        if (attendeeIds == null || attendeeIds.isEmpty()) return List.of();
        List<Long> uniqueIds = attendeeIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<User> users = userRepository.findAllById(uniqueIds);
        if (users.size() != uniqueIds.size()) {
            Set<Long> existingIds = users.stream().map(User::getId).collect(Collectors.toSet());
            List<Long> missingIds = uniqueIds.stream().filter(id -> !existingIds.contains(id)).collect(Collectors.toList());
            throw new MeetingValidationException("Invalid attendeeIds: " + missingIds);
        }
        return uniqueIds;
    }

    private Map<Long, String> buildUserDepartmentMap(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<Long, String> userToDept = new HashMap<>();
        for (Employee employee : employeeRepository.findByUserIdIn(new ArrayList<>(new LinkedHashSet<>(userIds)))) {
            if (employee.getUserId() == null || userToDept.containsKey(employee.getUserId())) {
                continue;
            }

            userToDept.put(employee.getUserId(), employee.getDepartmentName());
        }

        return userToDept;
    }
}
