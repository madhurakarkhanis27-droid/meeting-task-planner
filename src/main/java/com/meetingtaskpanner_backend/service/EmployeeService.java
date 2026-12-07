package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.EmployeeDTO;
import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.entity.Employee;
import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.exception.ResourceNotFoundException;
import com.meetingtaskpanner_backend.repository.EmployeeRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.util.PageMapper;
import com.meetingtaskpanner_backend.util.PaginationUtils;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;

    public EmployeeService(EmployeeRepository employeeRepository, UserRepository userRepository) {
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
    }

    public List<EmployeeDTO> getAllEmployees() {
        List<Employee> employees = employeeRepository.findAll();
        return employees.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public PagedResponseDTO<EmployeeDTO> getAllEmployees(int page, int size) {
        return PageMapper.toPagedResponse(employeeRepository.findAll(
                PaginationUtils.createPageable(page, size, "id", Sort.Direction.ASC)
        ).map(this::mapToDTO));
    }

    public EmployeeDTO getEmployeeById(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + id));
        return mapToDTO(employee);
    }

    public EmployeeDTO getEmployeeByUserId(Long userId) {
        Employee employee = employeeRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found for user id: " + userId));
        return mapToDTO(employee);
    }

    public List<EmployeeDTO> getEmployeesByDepartment(String department) {
        List<Employee> employees = employeeRepository.findByDepartment_NameIgnoreCase(department);
        return employees.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public PagedResponseDTO<EmployeeDTO> getEmployeesByDepartment(String department, int page, int size) {
        return PageMapper.toPagedResponse(employeeRepository.findByDepartment_NameIgnoreCase(
                department,
                PaginationUtils.createPageable(page, size, "id", Sort.Direction.ASC)
        ).map(this::mapToDTO));
    }

    private EmployeeDTO mapToDTO(Employee employee) {
        User user = userRepository.findById(employee.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found for employee with user id: " + employee.getUserId()));
        
        return new EmployeeDTO(
                employee.getId(),
                employee.getUserId(),
                user.getName(),
                user.getEmail(),
                employee.getDepartmentName(),
                user.getRole()
        );
    }
}
