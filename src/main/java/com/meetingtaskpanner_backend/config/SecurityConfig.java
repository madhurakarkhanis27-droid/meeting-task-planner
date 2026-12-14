
package com.meetingtaskpanner_backend.config;

import com.meetingtaskpanner_backend.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfigurationSource;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final CorsConfigurationSource corsConfigurationSource;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthFilter,
            CorsConfigurationSource corsConfigurationSource) {

        this.jwtAuthFilter = jwtAuthFilter;
        this.corsConfigurationSource = corsConfigurationSource;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        CsrfTokenRequestAttributeHandler requestHandler =
                new CsrfTokenRequestAttributeHandler();

        requestHandler.setCsrfRequestAttributeName(null);

        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(
                    CookieCsrfTokenRepository.withHttpOnlyFalse()
                )
                .csrfTokenRequestHandler(requestHandler)
                .ignoringRequestMatchers(
                    "/api/auth/login",
                    "/api/auth/logout"
                )
            )

            .cors(cors ->
                cors.configurationSource(corsConfigurationSource)
            )

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                // Public endpoints
                .requestMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs",
                    "/v3/api-docs/**"
                ).permitAll()

                .requestMatchers("/api/auth/**").permitAll()

                // Collector dashboard
                .requestMatchers("/api/dashboard/collector/**")
                .hasAnyRole("COLLECTOR", "ORGANIZER", "ADMIN")

                // Organizer dashboard
                .requestMatchers("/api/dashboard/organizer/**")
                .hasAnyRole("ORGANIZER", "ADMIN")

                // Employee dashboard
                .requestMatchers("/api/dashboard/employee/**")
                .hasAnyRole("EMPLOYEE", "TEAM_LEAD")

                // Project managers may read only their own attendee meetings;
                // MeetingService enforces the user-ID ownership check.
                .requestMatchers(HttpMethod.GET, "/api/meetings/attendee/**")
                .hasAnyRole(
                    "ORGANIZER",
                    "COLLECTOR",
                    "EMPLOYEE",
                    "PROJECT_MANAGER",
                    "ADMIN"
                )

                // Meeting APIs (write operations remain restricted to existing roles)
                .requestMatchers(
                    "/api/meetings",
                    "/api/meetings/**"
                ).hasAnyRole(
                    "ORGANIZER",
                    "COLLECTOR",
                    "EMPLOYEE",
                    "ADMIN"
                )

                // Department APIs
                .requestMatchers(
                    "/api/departments",
                    "/api/departments/**"
                ).authenticated()

                // Task and project-task APIs
                // Task reads are company-wide. Keep every write method under
                // the existing role allowlist below.
                .requestMatchers(HttpMethod.GET, "/api/tasks", "/api/tasks/**")
                .authenticated()

                .requestMatchers(
                    "/api/tasks",
                    "/api/tasks/**"
                ).hasAnyRole(
                    "ORGANIZER",
                    "COLLECTOR",
                    "EMPLOYEE",
                    "PROJECT_MANAGER",
                    "TEAM_LEAD",
                    "ADMIN"
                )

                // Meeting notes
                .requestMatchers(
                    "/api/meeting-notes",
                    "/api/meeting-notes/**"
                ).hasAnyRole(
                    "ORGANIZER",
                    "COLLECTOR",
                    "EMPLOYEE",
                    "ADMIN"
                )

                // Attendance
                .requestMatchers(
                    "/api/attendance",
                    "/api/attendance/**"
                ).hasAnyRole(
                    "ORGANIZER",
                    "COLLECTOR",
                    "EMPLOYEE",
                    "TEAM_LEAD",
                    "ADMIN"
                )

                // Attachments
                .requestMatchers(
                    "/api/attachments",
                    "/api/attachments/**"
                ).authenticated()

                // Users
                .requestMatchers(
                    "/api/users",
                    "/api/users/**"
                ).authenticated()

                // Employees
                .requestMatchers(
                    "/api/employees",
                    "/api/employees/**"
                ).authenticated()

                // User logs
                .requestMatchers(
                    "/api/user-logs",
                    "/api/user-logs/**"
                ).hasAnyRole(
                    "ORGANIZER",
                    "COLLECTOR",
                    "ADMIN"
                )

                // Reports
                .requestMatchers(
                    "/api/dashboard/reports/**"
                ).authenticated()

                // All other end points
                .anyRequest().authenticated()
            )

            .exceptionHandling(exception -> exception
                .authenticationEntryPoint(unauthorizedEntryPoint())
            )

            .addFilterBefore(
                jwtAuthFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }

    @Bean
    public AuthenticationEntryPoint unauthorizedEntryPoint() {

        return (request, response, authException) -> {

            response.setStatus(
                HttpServletResponse.SC_UNAUTHORIZED
            );

            response.setContentType("application/json");

            response.getWriter().write(
                "{\"message\": \"Unauthorized: Please log in again.\"}"
            );
        };
    }
}
