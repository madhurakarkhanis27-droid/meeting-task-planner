package com.meetingtaskpanner_backend.dto;

public class AuthResponse {
    private String token;
    private String refreshToken;
    private UserData user;

    public AuthResponse() {
    }

    public AuthResponse(String token, String refreshToken, UserData user) {
        this.token = token;
        this.refreshToken = refreshToken;
        this.user = user;
    }

    public static class UserData {
        private Long id;
        private String name;
        private String role;
        private String department;
        private String lastLoginAt;

        public UserData() {
        }

        public UserData(Long id, String name, String role, String department, String lastLoginAt) {
            this.id = id;
            this.name = name;
            this.role = role;
            this.department = department;
            this.lastLoginAt = lastLoginAt;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public String getDepartment() {
            return department;
        }

        public void setDepartment(String department) {
            this.department = department;
        }

        public String getLastLoginAt() {
            return lastLoginAt;
        }

        public void setLastLoginAt(String lastLoginAt) {
            this.lastLoginAt = lastLoginAt;
        }
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public UserData getUser() {
        return user;
    }

    public void setUser(UserData user) {
        this.user = user;
    }
}
