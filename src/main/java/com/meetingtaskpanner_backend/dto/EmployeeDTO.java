package com.meetingtaskpanner_backend.dto;

import com.meetingtaskpanner_backend.entity.Role;

public class EmployeeDTO {
    private Long id;
    private Long userId;
    private String name;
    private String email;
    private String department;
    private Role role;

    public EmployeeDTO() {}

    public EmployeeDTO(Long id, Long userId, String name, String email, String department, Role role) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.department = department;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
