package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.DepartmentDTO;
import com.meetingtaskpanner_backend.entity.Department;
import com.meetingtaskpanner_backend.repository.DepartmentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    public List<DepartmentDTO> getAllDepartments() {
        return departmentRepository.findAll(Sort.by(Sort.Direction.ASC, "name")).stream()
                .filter(this::isDepartmentActive)
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public DepartmentDTO createDepartment(DepartmentDTO request) {
        String normalizedName = normalizeName(request != null ? request.getName() : null);
        if (normalizedName == null || normalizedName.isBlank()) {
            throw new IllegalArgumentException("Department name is required");
        }

        Optional<Department> existingDepartment = findByNameIgnoreCase(normalizedName);
        if (existingDepartment.isPresent()) {
            Department department = existingDepartment.get();
            if (isDepartmentActive(department)) {
                throw new IllegalArgumentException("Department already exists: " + normalizedName);
            }

            department.setName(normalizedName);
            department.setActive(true);
            return mapToDTO(departmentRepository.save(department));
        }

        Department department = new Department();
        department.setName(normalizedName);
        department.setActive(true);
        return mapToDTO(departmentRepository.save(department));
    }

    public DepartmentDTO updateDepartment(Long id, DepartmentDTO request) {
        Department department = departmentRepository.findById(id)
                .filter(this::isDepartmentActive)
                .orElseThrow(() -> new IllegalArgumentException("Department not found"));

        String normalizedName = normalizeName(request != null ? request.getName() : null);
        if (normalizedName == null || normalizedName.isBlank()) {
            throw new IllegalArgumentException("Department name is required");
        }

        Optional<Department> existingDepartment = findByNameIgnoreCase(normalizedName);
        if (existingDepartment.isPresent() && !existingDepartment.get().getId().equals(id)) {
            throw new IllegalArgumentException("Department already exists: " + normalizedName);
        }

        department.setName(normalizedName);
        department.setActive(true);
        return mapToDTO(departmentRepository.save(department));
    }

    public void deleteDepartment(Long id) {
        Department department = departmentRepository.findById(id)
                .filter(this::isDepartmentActive)
                .orElseThrow(() -> new IllegalArgumentException("Department not found"));
        department.setActive(false);
        departmentRepository.save(department);
    }

    public Department findRequiredDepartment(String departmentName) {
        String normalizedName = normalizeName(departmentName);
        if (normalizedName == null || normalizedName.isBlank()) {
            throw new IllegalArgumentException("Department is required");
        }

        return findActiveByNameIgnoreCase(normalizedName)
                .orElseThrow(() -> new IllegalArgumentException("Department not found: " + normalizedName));
    }

    public Department orCreateRequiredDepartment(String departmentName) {
        String normalizedName = normalizeName(departmentName);
        if (normalizedName == null || normalizedName.isBlank()) {
            throw new IllegalArgumentException("Department is required");
        }

        Optional<Department> activeDepartment = findActiveByNameIgnoreCase(normalizedName);
        if (activeDepartment.isPresent()) {
            return activeDepartment.get();
        }

        return findByNameIgnoreCase(normalizedName)
                .map(department -> {
                    department.setName(normalizedName);
                    department.setActive(true);
                    return departmentRepository.save(department);
                })
                .orElseGet(() -> {
                    Department department = new Department();
                    department.setName(normalizedName);
                    department.setActive(true);
                    return departmentRepository.save(department);
                });
    }

    private Optional<Department> findByNameIgnoreCase(String departmentName) {
        return departmentRepository.findAll().stream()
                .filter(department -> department.getName() != null && department.getName().equalsIgnoreCase(departmentName))
                .findFirst();
    }

    private Optional<Department> findActiveByNameIgnoreCase(String departmentName) {
        return departmentRepository.findAll().stream()
                .filter(this::isDepartmentActive)
                .filter(department -> department.getName() != null && department.getName().equalsIgnoreCase(departmentName))
                .findFirst();
    }

    private boolean isDepartmentActive(Department department) {
        return department != null && department.isActive();
    }

    private String normalizeName(String name) {
        return name == null ? null : name.trim().replaceAll("\\s{2,}", " ");
    }

    private DepartmentDTO mapToDTO(Department department) {
        return new DepartmentDTO(department.getId(), department.getName());
    }
}
