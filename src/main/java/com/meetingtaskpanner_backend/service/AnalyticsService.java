package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.dashboard.ActivityDTO;
import com.meetingtaskpanner_backend.dto.dashboard.AttendanceTaskCorrelationDTO;
import com.meetingtaskpanner_backend.dto.dashboard.BacklogTrendDTO;
import com.meetingtaskpanner_backend.dto.dashboard.CollectorDashboardDTO;
import com.meetingtaskpanner_backend.dto.dashboard.DepartmentFinancialYearTrendDTO;
import com.meetingtaskpanner_backend.dto.dashboard.DepartmentPerformanceDTO;
import com.meetingtaskpanner_backend.dto.dashboard.DepartmentProductivityMatrixDTO;
import com.meetingtaskpanner_backend.dto.dashboard.DepartmentTaskRatioDTO;
import com.meetingtaskpanner_backend.dto.dashboard.EmployeeBottleneckDTO;
import com.meetingtaskpanner_backend.dto.dashboard.EmployeeDashboardDTO;
import com.meetingtaskpanner_backend.dto.dashboard.EmployeePerformanceDTO;
import com.meetingtaskpanner_backend.dto.dashboard.MeetingSummaryDTO;
import com.meetingtaskpanner_backend.dto.dashboard.MeetingTypeImpactDTO;
import com.meetingtaskpanner_backend.dto.dashboard.MonthlyCountDTO;
import com.meetingtaskpanner_backend.dto.dashboard.OrganizerDashboardDTO;
import com.meetingtaskpanner_backend.dto.dashboard.StatusCountDTO;
import com.meetingtaskpanner_backend.dto.dashboard.TaskSummaryDTO;
import com.meetingtaskpanner_backend.entity.Attendance;
import com.meetingtaskpanner_backend.entity.Meeting;
import com.meetingtaskpanner_backend.entity.MeetingParticipant;
import com.meetingtaskpanner_backend.entity.MeetingStatus;
import com.meetingtaskpanner_backend.entity.Task;
import com.meetingtaskpanner_backend.entity.TaskAssignedUser;
import com.meetingtaskpanner_backend.entity.TaskStatus;
import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.repository.AttendanceRepository;
import com.meetingtaskpanner_backend.repository.MeetingParticipantRepository;
import com.meetingtaskpanner_backend.repository.MeetingRepository;
import com.meetingtaskpanner_backend.repository.TaskAssignedUserRepository;
import com.meetingtaskpanner_backend.repository.TaskRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final MeetingRepository meetingRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;
    private final TaskAssignedUserRepository taskAssignedUserRepository;
    private final AttendanceRepository attendanceRepository;
    private final ReportService reportService;
    
    private static final List<TaskStatus> INACTIVE_TASK_STATUSES = Arrays.asList(TaskStatus.COMPLETED, TaskStatus.CLOSED);
    private static final List<MeetingStatus> PLANNED_MEETING_STATUSES = Arrays.asList(MeetingStatus.PLANNED, MeetingStatus.SCHEDULED);

    public AnalyticsService(MeetingRepository meetingRepository,
                            TaskRepository taskRepository,
                            UserRepository userRepository,
                            MeetingParticipantRepository meetingParticipantRepository,
                            TaskAssignedUserRepository taskAssignedUserRepository,
                            AttendanceRepository attendanceRepository,
                            ReportService reportService) {
        this.meetingRepository = meetingRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.meetingParticipantRepository = meetingParticipantRepository;
        this.taskAssignedUserRepository = taskAssignedUserRepository;
        this.attendanceRepository = attendanceRepository;
        this.reportService = reportService;
    }

    public byte[] getReport(String reportId, String format) {
        try {
            return reportService.generateGlobalReport(reportId, format);
        } catch (java.io.IOException e) {
            throw new RuntimeException("Failed to generate report", e);
        }
    }

    public CollectorDashboardDTO getCollectorData() {
        List<Meeting> allMeetings = meetingRepository.findAll();
        List<Task> allTasks = taskRepository.findAll();
        
        long totalTasks = allTasks.size();
        long totalMeetings = allMeetings.size();
        
        long plannedMeetingsCount = allMeetings.stream()
            .filter(m -> m.getStatus() != null && PLANNED_MEETING_STATUSES.contains(m.getStatus()))
            .count();
        long ongoingMeetingsCount = allMeetings.stream()
            .filter(m -> m.getStatus() == MeetingStatus.ONGOING)
            .count();
        long completedMeetingsCount = allMeetings.stream()
            .filter(m -> m.getStatus() == MeetingStatus.COMPLETED)
            .count();
        long cancelledMeetingsCount = allMeetings.stream()
            .filter(m -> m.getStatus() == MeetingStatus.CANCELLED)
            .count();
        
        LocalDate now = LocalDate.now();
        long totalMeetingsThisMonth = allMeetings.stream()
            .filter(m -> m.getMeetingDate() != null && 
                        m.getMeetingDate().getMonth() == now.getMonth() && 
                        m.getMeetingDate().getYear() == now.getYear())
            .count();
        
        long activeTasks = allTasks.stream()
            .filter(t -> t.getStatus() != null && !INACTIVE_TASK_STATUSES.contains(t.getStatus()))
            .count();
        long inProgressTasks = allTasks.stream()
            .filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS)
            .count();
        long completedTasks = allTasks.stream()
            .filter(this::isCompletedTask)
            .count();
        
        // Critical overdue are active tasks with deadline before today
        long criticalOverdue = allTasks.stream()
            .filter(t -> t.getStatus() != null && !INACTIVE_TASK_STATUSES.contains(t.getStatus()) && 
                        t.getDeadline() != null && t.getDeadline().isBefore(now))
            .count();
            
        double overallCompletionRate = totalTasks == 0 ? 0 : (double) completedTasks / totalTasks * 100;

        Map<Long, Meeting> meetingMap = allMeetings.stream().collect(Collectors.toMap(Meeting::getId, m -> m));
        Map<Long, List<Task>> tasksByMeeting = allTasks.stream()
                .filter(t -> t.getMeetingId() != null)
                .collect(Collectors.groupingBy(Task::getMeetingId));

        List<DepartmentPerformanceDTO> deptPerformance = buildDepartmentPerformance(allTasks, meetingMap);
        List<EmployeePerformanceDTO> employeePerformance = buildEmployeePerformance(allTasks, allMeetings);
        List<DepartmentTaskRatioDTO> tasksPerMeetingRatio = buildTasksPerMeetingRatio(allMeetings, tasksByMeeting);
        List<AttendanceTaskCorrelationDTO> attendanceCorrelation = buildAttendanceCorrelation(allMeetings, tasksByMeeting);
        List<DepartmentProductivityMatrixDTO> productivityMatrix = buildDepartmentProductivityMatrix(allMeetings, tasksByMeeting);
        List<MeetingTypeImpactDTO> meetingTypeImpact = buildMeetingTypeImpact(allMeetings, tasksByMeeting);
        List<BacklogTrendDTO> backlogTrend = buildBacklogTrend(allMeetings, tasksByMeeting);
        List<DepartmentFinancialYearTrendDTO> departmentFinancialYearTrend = buildDepartmentFinancialYearTrend(allMeetings, tasksByMeeting);

        // Efficiency score calculation based only on tasks associated with meetings
        List<Task> meetingAssociatedTasks = allTasks.stream()
                .filter(t -> t.getMeetingId() != null)
                .collect(Collectors.toList());
        long meetingEfficiencyTotalTasks = meetingAssociatedTasks.size();
        long meetingEfficiencyCompletedTasks = meetingAssociatedTasks.stream()
                .filter(this::isCompletedTask)
                .count();
        double meetingEfficiencyScore = meetingEfficiencyTotalTasks == 0 ? 0 : 
                (double) meetingEfficiencyCompletedTasks / meetingEfficiencyTotalTasks * 100;

        // Optimization: Pre-fetch user names and task counts to avoid N+1 queries
        Map<Long, String> userNames = userRepository.findAll().stream()
            .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));
        
        Map<Long, Long> taskCountsMap = allTasks.stream()
            .filter(t -> t.getMeetingId() != null)
            .collect(Collectors.groupingBy(Task::getMeetingId, Collectors.counting()));

        List<MeetingSummaryDTO> recentMeetings = meetingRepository.findRecentMeetings().stream()
            .limit(10)
            .map(m -> this.mapToMeetingSummaryDTO(m, userNames, taskCountsMap))
            .collect(Collectors.toList());

        // New: Task Status Distribution for Graph
        Map<TaskStatus, Long> statusCounts = allTasks.stream()
            .collect(Collectors.groupingBy(Task::getStatus, Collectors.counting()));

        List<StatusCountDTO> taskStatusDistribution = Arrays.stream(TaskStatus.values())
            .map(status -> {
                String color = switch (status) {
                    case PENDING -> "#36A2EB";
                    case IN_PROGRESS -> "#FFCE56";
                    case COMPLETED -> "#4BC0C0";
                    case OVERDUE -> "#FF6384";
                    case CLOSED -> "#9966FF";
                };
                return new StatusCountDTO(status.name(), statusCounts.getOrDefault(status, 0L), color);
            })
            .collect(Collectors.toList());

        // New: Meeting Frequency (Last 6 Months) for Graph
        LocalDate sixMonthsAgo = LocalDate.now().minusMonths(5).withDayOfMonth(1);
        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
        
        Map<String, Long> monthlyMeetings = allMeetings.stream()
            .filter(m -> !m.getMeetingDate().isBefore(sixMonthsAgo))
            .collect(Collectors.groupingBy(m -> 
                m.getMeetingDate().format(monthFormatter),
                Collectors.counting()
            ));

        List<MonthlyCountDTO> meetingFrequency = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            String month = sixMonthsAgo.plusMonths(i).format(monthFormatter);
            meetingFrequency.add(new MonthlyCountDTO(month, monthlyMeetings.getOrDefault(month, 0L)));
        }

        List<MeetingSummaryDTO> allMeetingsDir = allMeetings.stream()
            .map(m -> this.mapToMeetingSummaryDTO(m, userNames, taskCountsMap))
            .collect(Collectors.toList());

        return new CollectorDashboardDTO(
            totalMeetings,
            totalMeetingsThisMonth,
            totalTasks,
            completedTasks,
            activeTasks,
            inProgressTasks,
            plannedMeetingsCount,
            ongoingMeetingsCount,
            completedMeetingsCount,
            cancelledMeetingsCount,
            overallCompletionRate,
            criticalOverdue,
            deptPerformance,
            employeePerformance,
            recentMeetings,
            tasksPerMeetingRatio,
            meetingEfficiencyScore,
            meetingEfficiencyCompletedTasks,
            meetingEfficiencyTotalTasks,
            attendanceCorrelation,
            productivityMatrix,
            meetingTypeImpact,
            backlogTrend,
            taskStatusDistribution,
            meetingFrequency,
            departmentFinancialYearTrend,
            allMeetingsDir
        );
    }

    public OrganizerDashboardDTO getOrganizerData(Long organizerId) {
        List<Meeting> organizerMeetings = meetingRepository.findMeetingsByOrganizer(organizerId);
        List<Long> meetingIds = organizerMeetings.stream().map(Meeting::getId).collect(Collectors.toList());
        List<Task> allOrganizerTasks = meetingIds.isEmpty()
            ? List.of()
            : taskRepository.findByMeetingIdIn(meetingIds);
        LocalDate today = LocalDate.now();

        long tasksAssignedCompleted = allOrganizerTasks.stream()
            .filter(this::isCompletedTask)
            .count();
        
        long teamOverdueTasks = allOrganizerTasks.stream()
            .filter(t -> t.getStatus() != null && !INACTIVE_TASK_STATUSES.contains(t.getStatus()) && 
                        t.getDeadline() != null && t.getDeadline().isBefore(today))
            .count();

        // Match the visible dashboard cards: pending includes all unresolved work except in-progress.
        long tasksAssignedPending = allOrganizerTasks.stream()
            .filter(t -> t.getStatus() != null
                        && !INACTIVE_TASK_STATUSES.contains(t.getStatus())
                        && t.getStatus() != TaskStatus.IN_PROGRESS)
            .count();
        
        long tasksAssignedTotal = allOrganizerTasks.size();
        double completionRate = tasksAssignedTotal == 0 ? 0 : (double) tasksAssignedCompleted / tasksAssignedTotal * 100;

        List<Task> recentTasks = allOrganizerTasks.stream()
            .sorted(Comparator.comparing(Task::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .limit(5)
            .collect(Collectors.toList());
        List<ActivityDTO> recentActivities = recentTasks.stream()
            .map(t -> new ActivityDTO(
                getAssignedUserNames(t.getId()),
                "updated task to " + t.getStatus(),
                t.getTitle(),
                t.getUpdatedAt()
            ))
            .collect(Collectors.toList());

        // List<Task> allOrganizerTasks moved up for calculations
        Map<String, List<Task>> tasksByDept = allOrganizerTasks.stream()
            .collect(Collectors.groupingBy(t -> t.getDepartment() != null ? t.getDepartment() : "Unknown"));

        Map<Long, List<Task>> organizerTasksByMeeting = allOrganizerTasks.stream()
            .filter(t -> t.getMeetingId() != null)
            .collect(Collectors.groupingBy(Task::getMeetingId));

        List<DepartmentPerformanceDTO> deptPerformance = tasksByDept.entrySet().stream()
            .map(entry -> {
                long total = entry.getValue().size();
                long completed = entry.getValue().stream().filter(this::isCompletedTask).count();
                double rate = total == 0 ? 0 : (double) completed / total * 100;
                return new DepartmentPerformanceDTO(entry.getKey(), total, completed, rate);
            })
            .collect(Collectors.toList());
        List<EmployeePerformanceDTO> employeePerformance = buildEmployeePerformance(allOrganizerTasks, organizerMeetings);
        List<AttendanceTaskCorrelationDTO> attendanceCorrelation = buildAttendanceCorrelation(organizerMeetings, organizerTasksByMeeting);
        List<DepartmentFinancialYearTrendDTO> departmentFinancialYearTrend = buildDepartmentFinancialYearTrend(organizerMeetings, organizerTasksByMeeting);

        List<Task> overdueTasks = allOrganizerTasks.stream()
            .filter(t -> t.getStatus() != null && !INACTIVE_TASK_STATUSES.contains(t.getStatus()) && 
                        t.getDeadline() != null && t.getDeadline().isBefore(today))
            .collect(Collectors.toList());
        
        Map<Long, List<Task>> userOverdueTasks = overdueTasks.stream()
            .flatMap(task -> taskAssignedUserRepository.findByTaskId(task.getId()).stream()
                .map(assignedUser -> Map.entry(assignedUser.getUserId(), task)))
            .collect(Collectors.groupingBy(Map.Entry::getKey, Collectors.mapping(Map.Entry::getValue, Collectors.toList())));

        List<EmployeeBottleneckDTO> bottlenecks = userOverdueTasks.entrySet().stream()
            .sorted((e1, e2) -> Integer.compare(e2.getValue().size(), e1.getValue().size()))
            .limit(5)
            .map(entry -> {
                Long userId = entry.getKey();
                List<Task> userTasks = entry.getValue();
                String name = userRepository.findById(userId).map(User::getName).orElse("Unknown");
                
                LocalDate oldestDate = userTasks.stream()
                    .map(Task::getDeadline)
                    .filter(java.util.Objects::nonNull)
                    .min(LocalDate::compareTo)
                    .orElse(null);
                
                long daysOverdue = oldestDate != null ? java.time.temporal.ChronoUnit.DAYS.between(oldestDate, today) : 0;
                
                String formattedDate = oldestDate != null ? oldestDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")) : null;
                
                return new EmployeeBottleneckDTO(name, getInitials(name), (long) userTasks.size(), formattedDate, daysOverdue);
            })
            .collect(Collectors.toList());

        // Optimization: Use pre-fetched data for organizer meetings
        Map<Long, Long> organizerTaskCounts = allOrganizerTasks.stream()
            .collect(Collectors.groupingBy(Task::getMeetingId, Collectors.counting()));
        
        Map<Long, String> userNamesMap = userRepository.findAll().stream()
            .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));

        List<MeetingSummaryDTO> myMeetings = organizerMeetings.stream()
            .map(m -> this.mapToMeetingSummaryDTO(m, userNamesMap, organizerTaskCounts))
            .collect(Collectors.toList());

        // New: Task Status Distribution for Graph
        Map<TaskStatus, Long> statusCounts = allOrganizerTasks.stream()
            .collect(Collectors.groupingBy(Task::getStatus, Collectors.counting()));

        List<StatusCountDTO> taskStatusDistribution = Arrays.stream(TaskStatus.values())
            .map(status -> {
                String color = switch (status) {
                    case PENDING -> "#36A2EB";
                    case IN_PROGRESS -> "#FFCE56";
                    case COMPLETED -> "#4BC0C0";
                    case OVERDUE -> "#FF6384";
                    case CLOSED -> "#9966FF";
                };
                return new StatusCountDTO(status.name(), statusCounts.getOrDefault(status, 0L), color);
            })
            .collect(Collectors.toList());

        // New: Meeting Frequency (Last 6 Months) for Graph
        LocalDate sixMonthsAgo = LocalDate.now().minusMonths(5).withDayOfMonth(1);
        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
        
        Map<String, Long> monthlyMeetings = organizerMeetings.stream()
            .filter(m -> !m.getMeetingDate().isBefore(sixMonthsAgo))
            .collect(Collectors.groupingBy(m -> 
                m.getMeetingDate().format(monthFormatter),
                Collectors.counting()
            ));

        List<MonthlyCountDTO> meetingFrequency = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            String month = sixMonthsAgo.plusMonths(i).format(monthFormatter);
            meetingFrequency.add(new MonthlyCountDTO(month, monthlyMeetings.getOrDefault(month, 0L)));
        }

        // Calculate status-specific meeting counts for organizer using pre-fetched list
        long plannedMeetingsCount = organizerMeetings.stream()
            .filter(m -> m.getStatus() != null && PLANNED_MEETING_STATUSES.contains(m.getStatus()))
            .count();
        long ongoingMeetingsCount = organizerMeetings.stream()
            .filter(m -> m.getStatus() == MeetingStatus.ONGOING)
            .count();
        long completedMeetingsCount = organizerMeetings.stream()
            .filter(m -> m.getStatus() == MeetingStatus.COMPLETED)
            .count();
        long cancelledMeetingsCount = organizerMeetings.stream()
            .filter(m -> m.getStatus() == MeetingStatus.CANCELLED)
            .count();

        return new OrganizerDashboardDTO(
            organizerMeetings.size(),
            plannedMeetingsCount,
            tasksAssignedPending,
            tasksAssignedCompleted,
            teamOverdueTasks,
            completionRate,
            meetingRepository.countPendingAttendanceByOrganizer(organizerId),
            myMeetings,
            bottlenecks,
            employeePerformance,
            recentActivities,
            deptPerformance,
            attendanceCorrelation,
            taskStatusDistribution,
            meetingFrequency,
            departmentFinancialYearTrend,
            tasksAssignedTotal,
            ongoingMeetingsCount,
            completedMeetingsCount,
            cancelledMeetingsCount
        );
    }

    public EmployeeDashboardDTO getEmployeeData(Long userId) {
        List<Long> upcomingMeetingIds = meetingParticipantRepository.findByUserId(userId).stream()
            .map(MeetingParticipant::getMeetingId)
            .collect(Collectors.toList());

        long upcomingCount = 0;
        if (!upcomingMeetingIds.isEmpty()) {
            upcomingCount = meetingRepository.findAllById(upcomingMeetingIds).stream()
                .filter(m -> m.getMeetingDate().isAfter(LocalDate.now().minusDays(1)))
                .count();
        }

        List<Long> userTaskIds = taskAssignedUserRepository.findByUserId(userId).stream()
            .map(TaskAssignedUser::getTaskId)
            .collect(Collectors.toList());

        List<Task> userTasks = taskRepository.findAllById(userTaskIds);

        return new EmployeeDashboardDTO(
            mapTasksToSummary(userTasks.stream().filter(t -> t.getStatus() == TaskStatus.PENDING).collect(Collectors.toList()), userId),
            mapTasksToSummary(userTasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).collect(Collectors.toList()), userId),
            mapTasksToSummary(userTasks.stream().filter(this::isCompletedTask).collect(Collectors.toList()), userId),
            upcomingCount
        );
    }

    private List<DepartmentPerformanceDTO> buildDepartmentPerformance(List<Task> allTasks, Map<Long, Meeting> meetingMap) {
        Map<String, List<Task>> tasksByDept = allTasks.stream()
            .filter(t -> t.getDepartment() != null && !t.getDepartment().isEmpty())
            .collect(Collectors.groupingBy(Task::getDepartment));

        return tasksByDept.entrySet().stream()
            .map(entry -> {
                long total = entry.getValue().size();
                long completed = entry.getValue().stream().filter(this::isCompletedTask).count();
                double rate = total == 0 ? 0 : (double) completed / total * 100;
                return new DepartmentPerformanceDTO(entry.getKey(), total, completed, rate);
            })
            .sorted(Comparator.comparing(DepartmentPerformanceDTO::getDepartment))
            .collect(Collectors.toList());
    }

    private List<EmployeePerformanceDTO> buildEmployeePerformance(List<Task> tasks, List<Meeting> meetings) {
        if ((tasks == null || tasks.isEmpty()) && (meetings == null || meetings.isEmpty())) {
            return List.of();
        }

        Set<Long> meetingIds = meetings == null ? Set.of() : meetings.stream()
            .map(Meeting::getId)
            .collect(Collectors.toSet());

        Map<Long, Task> taskMap = tasks == null ? Map.of() : tasks.stream()
            .collect(Collectors.toMap(Task::getId, task -> task, (left, right) -> left));

        List<TaskAssignedUser> assignments = taskAssignedUserRepository.findAll().stream()
            .filter(assignment -> taskMap.containsKey(assignment.getTaskId()))
            .collect(Collectors.toList());

        Map<Long, List<TaskAssignedUser>> assignmentsByUser = assignments.stream()
            .collect(Collectors.groupingBy(TaskAssignedUser::getUserId));

        Map<Long, Long> attendanceMeetingCounts = meetingIds.isEmpty() ? Map.of() : meetingParticipantRepository.findAll().stream()
            .filter(participant -> meetingIds.contains(participant.getMeetingId()))
            .collect(Collectors.groupingBy(MeetingParticipant::getUserId, Collectors.counting()));

        Map<Long, Long> presentAttendanceCounts = meetingIds.isEmpty() ? Map.of() : attendanceRepository.findByMeetingIdIn(new ArrayList<>(meetingIds)).stream()
            .filter(Attendance::isPresent)
            .collect(Collectors.groupingBy(Attendance::getUserId, Collectors.counting()));

        Set<Long> relevantUserIds = java.util.stream.Stream.concat(
                assignmentsByUser.keySet().stream(),
                java.util.stream.Stream.concat(attendanceMeetingCounts.keySet().stream(), presentAttendanceCounts.keySet().stream())
            )
            .collect(Collectors.toSet());

        Map<Long, User> usersById = userRepository.findAllById(relevantUserIds).stream()
            .collect(Collectors.toMap(User::getId, user -> user, (left, right) -> left));

        LocalDate today = LocalDate.now();

        return relevantUserIds.stream()
            .map(userId -> {
                User user = usersById.get(userId);
                if (user == null || user.getRole() == null || !"EMPLOYEE".equals(user.getRole().name())) {
                    return null;
                }

                List<TaskAssignedUser> userAssignments = assignmentsByUser.getOrDefault(userId, List.of());
                long totalTasks = userAssignments.size();
                long completedTasks = userAssignments.stream()
                    .filter(this::isCompletedAssignedTask)
                    .count();
                long overdueTasks = userAssignments.stream()
                    .filter(assignment -> !isCompletedAssignedTask(assignment))
                    .filter(assignment -> {
                        Task task = taskMap.get(assignment.getTaskId());
                        return task != null && task.getDeadline() != null && task.getDeadline().isBefore(today);
                    })
                    .count();

                long attendanceMeetings = attendanceMeetingCounts.getOrDefault(userId, 0L);
                long presentMeetings = presentAttendanceCounts.getOrDefault(userId, 0L);
                double attendanceRate = attendanceMeetings == 0 ? 0 : (double) presentMeetings / attendanceMeetings * 100;
                double completionRate = totalTasks == 0 ? 0 : (double) completedTasks / totalTasks * 100;

                if (totalTasks == 0 && attendanceMeetings == 0) {
                    return null;
                }

                return new EmployeePerformanceDTO(
                    user.getName(),
                    totalTasks,
                    completedTasks,
                    overdueTasks,
                    attendanceMeetings,
                    presentMeetings,
                    attendanceRate,
                    completionRate
                );
            })
            .filter(employeePerformance -> employeePerformance != null)
            .sorted(Comparator.comparingDouble(EmployeePerformanceDTO::getCompletionRate).reversed()
                .thenComparing(Comparator.comparingDouble(EmployeePerformanceDTO::getAttendanceRate).reversed())
                .thenComparing(Comparator.comparingLong(EmployeePerformanceDTO::getTotalTasks).reversed())
                .thenComparing(EmployeePerformanceDTO::getEmployeeName))
            .collect(Collectors.toList());
    }

    private List<DepartmentTaskRatioDTO> buildTasksPerMeetingRatio(List<Meeting> meetings, Map<Long, List<Task>> tasksByMeeting) {
        return meetings.stream()
            .collect(Collectors.groupingBy(meeting -> meeting.getDepartmentName() != null ? meeting.getDepartmentName() : "Unknown"))
            .entrySet().stream()
            .map(entry -> {
                long meetingsHeld = entry.getValue().size();
                long tasksGenerated = entry.getValue().stream().mapToLong(meeting -> tasksByMeeting.getOrDefault(meeting.getId(), List.of()).size()).sum();
                double average = meetingsHeld == 0 ? 0 : (double) tasksGenerated / meetingsHeld;
                return new DepartmentTaskRatioDTO(entry.getKey(), meetingsHeld, tasksGenerated, average);
            })
            .sorted(Comparator.comparingDouble(DepartmentTaskRatioDTO::averageTasksPerMeeting).reversed())
            .collect(Collectors.toList());
    }

    private List<AttendanceTaskCorrelationDTO> buildAttendanceCorrelation(List<Meeting> meetings, Map<Long, List<Task>> tasksByMeeting) {
        return meetings.stream()
            .map(meeting -> {
                List<Task> tasks = tasksByMeeting.getOrDefault(meeting.getId(), List.of());
                long totalTasks = tasks.size();
                if (totalTasks == 0) {
                    return null;
                }
                long completedTasks = tasks.stream().filter(this::isCompletedTask).count();
                long participants = meetingParticipantRepository.findByMeetingId(meeting.getId()).size();
                if (participants == 0) {
                    return null;
                }
                long present = attendanceRepository.findByMeetingId(meeting.getId()).stream().filter(Attendance::isPresent).count();
                double attendanceRate = (double) present / participants * 100;
                double completionRate = (double) completedTasks / totalTasks * 100;
                return new AttendanceTaskCorrelationDTO(meeting.getId(), meeting.getTitle(), meeting.getDepartmentName(), attendanceRate, completionRate, participants, present, totalTasks, completedTasks);
            })
            .filter(item -> item != null)
            .sorted(Comparator.comparingDouble(AttendanceTaskCorrelationDTO::attendanceRate))
            .collect(Collectors.toList());
    }

    private List<DepartmentProductivityMatrixDTO> buildDepartmentProductivityMatrix(List<Meeting> meetings, Map<Long, List<Task>> tasksByMeeting) {
        return meetings.stream()
            .collect(Collectors.groupingBy(meeting -> meeting.getDepartmentName() != null ? meeting.getDepartmentName() : "Unknown"))
            .entrySet().stream()
            .map(entry -> {
                List<Meeting> deptMeetings = entry.getValue();
                long totalMeetings = deptMeetings.size();
                long totalTasks = deptMeetings.stream()
                    .mapToLong(m -> tasksByMeeting.getOrDefault(m.getId(), List.of()).size())
                    .sum();
                long completedTasks = deptMeetings.stream()
                    .flatMap(m -> tasksByMeeting.getOrDefault(m.getId(), List.of()).stream())
                    .filter(this::isCompletedTask)
                    .count();
                
                double tasksPerMeeting = totalMeetings == 0 ? 0 : (double) totalTasks / totalMeetings;
                double completionRate = totalTasks == 0 ? 0 : (double) completedTasks / totalTasks * 100;
                
                return new DepartmentProductivityMatrixDTO(entry.getKey(), totalMeetings, totalTasks, completedTasks, tasksPerMeeting, completionRate);
            })
            .sorted(Comparator.comparingDouble(DepartmentProductivityMatrixDTO::completionRate).reversed())
            .collect(Collectors.toList());
    }

    private List<MeetingTypeImpactDTO> buildMeetingTypeImpact(List<Meeting> meetings, Map<Long, List<Task>> tasksByMeeting) {
        // This is a simplified version, in a real app you might have explicit meeting types
        Map<String, List<Meeting>> meetingsByType = meetings.stream()
            .collect(Collectors.groupingBy(m -> {
                String title = m.getTitle().toLowerCase();
                if (title.contains("review") || title.contains("status")) return "Review/Status";
                if (title.contains("planning") || title.contains("strategy")) return "Planning/Strategy";
                if (title.contains("emergency") || title.contains("urgent")) return "Emergency/Urgent";
                return "Operational/Other";
            }));

        return meetingsByType.entrySet().stream()
            .map(entry -> {
                List<Meeting> typeMeetings = entry.getValue();
                long count = typeMeetings.size();
                long tasks = typeMeetings.stream()
                    .mapToLong(m -> tasksByMeeting.getOrDefault(m.getId(), List.of()).size())
                    .sum();
                long resolved = typeMeetings.stream()
                    .flatMap(m -> tasksByMeeting.getOrDefault(m.getId(), List.of()).stream())
                    .filter(this::isCompletedTask)
                    .count();
                long pending = tasks - resolved;
                return new MeetingTypeImpactDTO(entry.getKey(), count, tasks, resolved, pending);
            })
            .collect(Collectors.toList());
    }

    private List<BacklogTrendDTO> buildBacklogTrend(List<Meeting> meetings, Map<Long, List<Task>> tasksByMeeting) {
        // Last 6 months trend
        LocalDate now = LocalDate.now();
        List<BacklogTrendDTO> trend = new ArrayList<>();
        
        for (int i = 5; i >= 0; i--) {
            LocalDate monthDate = now.minusMonths(i);
            String monthName = monthDate.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH));
            
            // This is simplified - in reality you'd want historical snapshot data
            long created = tasksByMeeting.values().stream()
                .flatMap(List::stream)
                .filter(t -> t.getCreatedAt() != null && 
                           t.getCreatedAt().getMonth() == monthDate.getMonth() && 
                           t.getCreatedAt().getYear() == monthDate.getYear())
                .count();
                
            long resolved = tasksByMeeting.values().stream()
                .flatMap(List::stream)
                .filter(t -> this.isCompletedTask(t) && 
                           t.getUpdatedAt() != null && 
                           t.getUpdatedAt().getMonth() == monthDate.getMonth() && 
                           t.getUpdatedAt().getYear() == monthDate.getYear())
                .count();
                
            trend.add(new BacklogTrendDTO(monthName, created, resolved));
        }
        
        return trend;
    }

    private List<DepartmentFinancialYearTrendDTO> buildDepartmentFinancialYearTrend(List<Meeting> meetings, Map<Long, List<Task>> tasksByMeeting) {
        List<Meeting> meetingsWithDates = meetings.stream()
            .filter(meeting -> meeting.getMeetingDate() != null)
            .collect(Collectors.toList());

        if (meetingsWithDates.isEmpty()) {
            return List.of();
        }

        int minFinancialYear = meetingsWithDates.stream()
            .map(Meeting::getMeetingDate)
            .mapToInt(this::getFinancialYearStart)
            .min()
            .orElse(getFinancialYearStart(LocalDate.now()));

        int maxFinancialYear = meetingsWithDates.stream()
            .map(Meeting::getMeetingDate)
            .mapToInt(this::getFinancialYearStart)
            .max()
            .orElse(minFinancialYear);

        Set<String> departments = meetingsWithDates.stream()
            .map(meeting -> normalizeDepartmentName(meeting.getDepartmentName()))
            .collect(Collectors.toCollection(java.util.TreeSet::new));

        Map<String, Map<Integer, FinancialYearTrendAccumulator>> trendByDepartment = new TreeMap<>();

        for (Meeting meeting : meetingsWithDates) {
            String department = normalizeDepartmentName(meeting.getDepartmentName());
            int financialYearStart = getFinancialYearStart(meeting.getMeetingDate());

            FinancialYearTrendAccumulator accumulator = trendByDepartment
                .computeIfAbsent(department, key -> new TreeMap<>())
                .computeIfAbsent(financialYearStart, key -> new FinancialYearTrendAccumulator());

            accumulator.meetingsHeld++;

            for (Task task : tasksByMeeting.getOrDefault(meeting.getId(), List.of())) {
                accumulator.tasksCreated++;
                accumulator.totalProgress += normalizeTaskProgress(task);
            }
        }

        List<DepartmentFinancialYearTrendDTO> trend = new ArrayList<>();

        for (String department : departments) {
            Map<Integer, FinancialYearTrendAccumulator> yearlyTrend = trendByDepartment.getOrDefault(department, Map.of());

            for (int financialYearStart = minFinancialYear; financialYearStart <= maxFinancialYear; financialYearStart++) {
                FinancialYearTrendAccumulator accumulator = yearlyTrend.getOrDefault(financialYearStart, new FinancialYearTrendAccumulator());
                double averageProgress = accumulator.tasksCreated == 0 ? 0 : (double) accumulator.totalProgress / accumulator.tasksCreated;

                trend.add(new DepartmentFinancialYearTrendDTO(
                    department,
                    formatFinancialYear(financialYearStart),
                    accumulator.meetingsHeld,
                    accumulator.tasksCreated,
                    averageProgress
                ));
            }
        }

        return trend;
    }

    private boolean isCompletedAssignedTask(TaskAssignedUser assignedUser) {
        return assignedUser != null
            && assignedUser.getStatus() != null
            && INACTIVE_TASK_STATUSES.contains(assignedUser.getStatus());
    }

    private int getFinancialYearStart(LocalDate date) {
        return date.getMonthValue() >= 4 ? date.getYear() : date.getYear() - 1;
    }

    private String formatFinancialYear(int startYear) {
        return "FY " + startYear + "-" + String.format("%02d", (startYear + 1) % 100);
    }

    private String normalizeDepartmentName(String departmentName) {
        return departmentName == null || departmentName.isBlank() ? "Unknown" : departmentName;
    }

    private int normalizeTaskProgress(Task task) {
        if (task == null || task.getProgress() == null) {
            return 0;
        }

        return Math.max(0, Math.min(100, task.getProgress()));
    }

    private MeetingSummaryDTO mapToMeetingSummaryDTO(Meeting m, Map<Long, String> userNames, Map<Long, Long> taskCounts) {
        return new MeetingSummaryDTO(
            m.getId(),
            m.getTitle(),
            m.getMeetingDate(),
            m.getStartTime().toString(),
            m.getDepartmentName(),
            m.getStatus().name(),
            userNames.getOrDefault(m.getUserId(), "Unknown"),
            taskCounts.getOrDefault(m.getId(), 0L)
        );
    }

    private List<TaskSummaryDTO> mapTasksToSummary(List<Task> tasks, Long currentUserId) {
        return tasks.stream()
            .map(t -> new TaskSummaryDTO(
                t.getId(),
                t.getTitle(),
                t.getDeadline(),
                t.getMeetingId() != null ? meetingRepository.findById(t.getMeetingId()).map(Meeting::getTitle).orElse("N/A") : "N/A",
                getAssignedUserNames(t.getId(), currentUserId),
                t.getStatus().name()
            ))
            .collect(Collectors.toList());
    }

    private boolean isCompletedTask(Task t) {
        return t.getStatus() == TaskStatus.COMPLETED || t.getStatus() == TaskStatus.CLOSED;
    }

    private static final class FinancialYearTrendAccumulator {
        private long meetingsHeld;
        private long tasksCreated;
        private long totalProgress;
    }

    private String getInitials(String name) {
        if (name == null || name.isEmpty()) return "??";
        String[] parts = name.split(" ");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    private String getAssignedUserNames(Long taskId) {
        return getAssignedUserNames(taskId, null);
    }

    private String getAssignedUserNames(Long taskId, Long currentUserId) {
        List<Long> userIds = taskAssignedUserRepository.findByTaskId(taskId).stream()
            .map(TaskAssignedUser::getUserId)
            .collect(Collectors.toList());
        
        // If currentUserId is provided, filter to only show their name.
        if (currentUserId != null) {
            userIds = userIds.stream().filter(id -> id.equals(currentUserId)).collect(Collectors.toList());
        }
        
        if (userIds.isEmpty()) return "Unassigned";
        return userRepository.findAllById(userIds).stream()
            .map(u -> u.getName() != null ? u.getName() : "Anonymous")
            .collect(Collectors.joining(", "));
    }
}
