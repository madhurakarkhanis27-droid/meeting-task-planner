
package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.WorkloadSummaryDTO;
import com.meetingtaskpanner_backend.entity.Employee;
import com.meetingtaskpanner_backend.entity.Task;
import com.meetingtaskpanner_backend.entity.TaskAssignedUser;
import com.meetingtaskpanner_backend.entity.TaskStatus;
import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.repository.EmployeeRepository;
import com.meetingtaskpanner_backend.repository.TaskAssignedUserRepository;
import com.meetingtaskpanner_backend.repository.TaskRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class WorkloadService {

    private final EmployeeRepository employeeRepository;
    private final TaskAssignedUserRepository taskAssignedUserRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public WorkloadService(
            EmployeeRepository employeeRepository,
            TaskAssignedUserRepository taskAssignedUserRepository,
            TaskRepository taskRepository,
            UserRepository userRepository) {

        this.employeeRepository = employeeRepository;
        this.taskAssignedUserRepository = taskAssignedUserRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    public List<WorkloadSummaryDTO> getWorkloadSummary() {

        List<Employee> employees = employeeRepository.findAll();

        List<Long> userIds = new ArrayList<>();

        for (Employee employee : employees) {
            if (employee.getUserId() != null) {
                userIds.add(employee.getUserId());
            }
        }

        Map<Long, User> usersById = new HashMap<>();

        for (User user : userRepository.findAllById(userIds)) {
            usersById.put(user.getId(), user);
        }

        List<WorkloadSummaryDTO> summaries = new ArrayList<>();

        for (Employee employee : employees) {

            User user = usersById.get(employee.getUserId());

            // Ignore employee records without an active user account.
            if (user == null) {
                continue;
            }

            WorkloadSummaryDTO summary = calculateEmployeeWorkload(
                    employee,
                    user
            );

            summaries.add(summary);
        }

        // Calculate relative workload using the highest active task count.
        long maximumActiveTasks = summaries.stream()
                .mapToLong(WorkloadSummaryDTO::getActiveTasks)
                .max()
                .orElse(0);

        for (WorkloadSummaryDTO summary : summaries) {

            double percentage = 0.0;

            if (maximumActiveTasks > 0) {
                percentage = (summary.getActiveTasks() * 100.0)
                        / maximumActiveTasks;
            }

            summary.setWorkloadPercentage(
                    Math.round(percentage * 100.0) / 100.0
            );
        }

        return summaries;
    }

    private WorkloadSummaryDTO calculateEmployeeWorkload(
            Employee employee,
            User user) {

        WorkloadSummaryDTO summary = new WorkloadSummaryDTO();

        summary.setId(employee.getId());
        summary.setName(user.getName());

        List<TaskAssignedUser> assignments =
                taskAssignedUserRepository.findByUserId(employee.getUserId());

        Set<Long> uniqueTaskIds = new HashSet<>();

        for (TaskAssignedUser assignment : assignments) {
            if (assignment.getTaskId() != null) {
                uniqueTaskIds.add(assignment.getTaskId());
            }
        }

        Map<Long, Task> tasksById = new HashMap<>();

        for (Task task : taskRepository.findAllById(uniqueTaskIds)) {
            tasksById.put(task.getId(), task);
        }

        LocalDate today = LocalDate.now();

        long totalTasks = 0;
        long activeTasks = 0;
        long pendingTasks = 0;
        long inProgressTasks = 0;
        long completedTasks = 0;
        long overdueTasks = 0;

        Set<Long> processedTaskIds = new HashSet<>();

        for (TaskAssignedUser assignment : assignments) {

            Long taskId = assignment.getTaskId();

            if (taskId == null || !processedTaskIds.add(taskId)) {
                continue;
            }

            Task task = tasksById.get(taskId);

            // Ignore assignments whose task no longer exists or is inactive.
            if (task == null) {
                continue;
            }

            totalTasks++;

            TaskStatus status = assignment.getStatus();

            boolean completed = status == TaskStatus.COMPLETED
                    || status == TaskStatus.CLOSED;

            if (completed) {
                completedTasks++;
            } else {
                activeTasks++;
            }

            if (status == TaskStatus.PENDING) {
                pendingTasks++;
            }

            if (status == TaskStatus.IN_PROGRESS) {
                inProgressTasks++;
            }

            // A task is overdue when its deadline has passed
            // and the employee has not completed or closed it.
            if (!completed
                    && task.getDeadline() != null
                    && task.getDeadline().isBefore(today)) {

                overdueTasks++;
            }
        }

        summary.setTotalTasks(totalTasks);
        summary.setActiveTasks(activeTasks);
        summary.setPendingTasks(pendingTasks);
        summary.setInProgressTasks(inProgressTasks);
        summary.setCompletedTasks(completedTasks);
        summary.setOverdueTasks(overdueTasks);

        return summary;
    }
}
