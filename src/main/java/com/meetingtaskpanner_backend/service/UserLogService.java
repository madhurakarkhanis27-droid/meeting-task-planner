package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.dto.UserLogDTO;
import com.meetingtaskpanner_backend.entity.Employee;
import com.meetingtaskpanner_backend.entity.Task;
import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.entity.UserLog;
import com.meetingtaskpanner_backend.repository.EmployeeRepository;
import com.meetingtaskpanner_backend.repository.TaskRepository;
import com.meetingtaskpanner_backend.repository.UserLogRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.util.PageMapper;
import com.meetingtaskpanner_backend.util.PaginationUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class UserLogService {

    private final UserLogRepository userLogRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final TaskRepository taskRepository;

    private static final Pattern TASK_ID_PATTERN = Pattern.compile("Task ID: (\\d+)");

    public UserLogService(UserLogRepository userLogRepository, UserRepository userRepository, 
                          EmployeeRepository employeeRepository, TaskRepository taskRepository) {
        this.userLogRepository = userLogRepository;
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.taskRepository = taskRepository;
    }

    public UserLog logAction(Long userId, String action, String details) {
        UserLog userLog = new UserLog(userId, action, details);
        return userLogRepository.save(userLog);
    }

    public UserLog logAction(Long userId, String action, String details, String ipAddress, String userAgent) {
        UserLog userLog = new UserLog(userId, action, details, ipAddress, userAgent);
        return userLogRepository.save(userLog);
    }

    public PagedResponseDTO<UserLogDTO> getAllLogs(String search, int page, int size) {
        Pageable pageable = PaginationUtils.createPageable(page, size, "id", Sort.Direction.DESC);
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        Page<UserLog> logPage = userLogRepository.findAllWithSearch(normalizedSearch, pageable);
        return mapToPagedResponse(logPage);
    }

    public PagedResponseDTO<UserLogDTO> getLogsByUser(Long userId, int page, int size) {
        Pageable pageable = PaginationUtils.createPageable(page, size, "id", Sort.Direction.DESC);
        Page<UserLog> logPage = userLogRepository.findByUserId(userId, pageable);
        return mapToPagedResponse(logPage);
    }

    public PagedResponseDTO<UserLogDTO> getLogsByAction(String action, int page, int size) {
        Pageable pageable = PaginationUtils.createPageable(page, size, "id", Sort.Direction.DESC);
        Page<UserLog> logPage = userLogRepository.findByAction(action, pageable);
        return mapToPagedResponse(logPage);
    }

    private PagedResponseDTO<UserLogDTO> mapToPagedResponse(Page<UserLog> logPage) {
        return PageMapper.toPagedResponse(logPage.map(this::mapToDTO));
    }

    private UserLogDTO mapToDTO(UserLog log) {
        String name = "Unknown";
        String email = "Unknown";
        String department = "Unknown";
        String taskStatus = resolveTaskStatus(log);

        Optional<User> userOpt = userRepository.findById(log.getUserId());
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            name = user.getName();
            email = user.getEmail();
        }

        Optional<Employee> employeeOpt = employeeRepository.findByUserId(log.getUserId());
        if (employeeOpt.isPresent()) {
            department = employeeOpt.get().getDepartmentName();
        }

        UserLogDTO dto = new UserLogDTO();
        dto.setId(log.getId());
        dto.setUserId(log.getUserId());
        dto.setUserName(name);
        dto.setUserEmail(email);
        dto.setDepartment(department);
        dto.setAction(log.getAction());
        dto.setDetails(log.getDetails());
        dto.setTaskStatus(taskStatus);
        dto.setTimestamp(log.getTimestamp());
        return dto;
    }

    private String resolveTaskStatus(UserLog log) {
        String action = log.getAction() == null ? "" : log.getAction().toUpperCase(Locale.ROOT);
        if (!action.contains("TASK")) {
            return null;
        }

        if (log.getDetails() == null) {
          return null;
        }

        Matcher matcher = TASK_ID_PATTERN.matcher(log.getDetails());
        if (!matcher.find()) {
            return null;
        }

        try {
            Long taskId = Long.valueOf(matcher.group(1));
            return taskRepository.findById(taskId)
                    .map(Task::getStatus)
                    .map(Enum::name)
                    .orElse(null);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
