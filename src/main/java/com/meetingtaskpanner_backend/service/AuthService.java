package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.AuthResponse;
import com.meetingtaskpanner_backend.dto.LoginRequest;
import com.meetingtaskpanner_backend.entity.IpAddress;
import com.meetingtaskpanner_backend.entity.RefreshToken;
import com.meetingtaskpanner_backend.entity.User;
import com.meetingtaskpanner_backend.entity.Employee;
import com.meetingtaskpanner_backend.exception.TokenRefreshException;
import com.meetingtaskpanner_backend.repository.EmployeeRepository;
import com.meetingtaskpanner_backend.repository.IpAddressRepository;
import com.meetingtaskpanner_backend.repository.RefreshTokenRepository;
import com.meetingtaskpanner_backend.repository.UserRepository;
import com.meetingtaskpanner_backend.security.JwtUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final IpAddressRepository ipAddressRepository;
    private final JwtUtils jwtUtils;
    private final AuthenticationManager authenticationManager;
    private final UserLogService userLogService;

    @Value("${app.jwtRefreshExpirationMs:604800000}")
    private Long refreshTokenDurationMs;

    public AuthService(UserRepository userRepository, 
                       EmployeeRepository employeeRepository, 
                       RefreshTokenRepository refreshTokenRepository,
                       IpAddressRepository ipAddressRepository,
                       JwtUtils jwtUtils, 
                       AuthenticationManager authenticationManager, 
                       UserLogService userLogService) {
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.ipAddressRepository = ipAddressRepository;
        this.jwtUtils = jwtUtils;
        this.authenticationManager = authenticationManager;
        this.userLogService = userLogService;
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String ipAddress, String userAgent) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        Optional<User> userOpt = userRepository.findByEmail(normalizedEmail);
        
        if (userOpt.isEmpty()) {
            throw new UsernameNotFoundException("Email not found...");
        }

        User user = userOpt.get();

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(user.getEmail(), request.getPassword())
            );
        } catch (BadCredentialsException e) {
            userLogService.logAction(user.getId(), "LOGIN_FAILED", "Invalid password attempt for email: " + user.getEmail(), ipAddress, userAgent);
            throw new BadCredentialsException("Incorrect password");
        }

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);
        ipAddressRepository.save(new IpAddress(user.getId(), ipAddress));

        UserDetails userDetails = org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .roles(user.getRole().name())
                .build();

        String token = jwtUtils.generateToken(userDetails, user.getId(), user.getRole().name());
        
        // Refresh Token Logic
        RefreshToken refreshToken = createRefreshToken(user);

        userLogService.logAction(user.getId(), "LOGIN", "User logged in successfully", ipAddress, userAgent);

        return new AuthResponse(token, refreshToken.getToken(), buildUserData(user));
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public RefreshToken createRefreshToken(User user) {
        // Find existing token or create new one to avoid Duplicate Key on user_id (OneToOne)
        RefreshToken refreshToken = refreshTokenRepository.findByUser(user)
                .orElseGet(() -> {
                    RefreshToken rt = new RefreshToken();
                    rt.setUser(user);
                    return rt;
                });
        
        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshTokenDurationMs));
        refreshToken.setToken(UUID.randomUUID().toString());
        
        return refreshTokenRepository.saveAndFlush(refreshToken);
    }

    public RefreshToken verifyExpiration(RefreshToken token) {
        if (token.getExpiryDate().isBefore(Instant.now())) {
            refreshTokenRepository.delete(token);
            throw new TokenRefreshException(token.getToken(), "Refresh token was expired. Please make a new signin request");
        }
        return token;
    }

    @Transactional
    public AuthResponse refreshToken(String refreshToken) {
        return refreshTokenRepository.findByToken(refreshToken)
                .map(this::verifyExpiration)
                .map(RefreshToken::getUser)
                .map(user -> {
                    UserDetails userDetails = org.springframework.security.core.userdetails.User.builder()
                            .username(user.getEmail())
                            .password(user.getPassword())
                            .roles(user.getRole().name())
                            .build();
                    String token = jwtUtils.generateToken(userDetails, user.getId(), user.getRole().name());
                    
                    // Rotate refresh token
                    RefreshToken newRefreshToken = createRefreshToken(user);

                    return new AuthResponse(token, newRefreshToken.getToken(), buildUserData(user));
                })
                .orElseThrow(() -> new TokenRefreshException(refreshToken, "Refresh token is not in database!"));
    }

    @Transactional
    public void logout(String refreshToken, String ipAddress, String userAgent) {
        String email = null;
        try {
            email = SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            // Context might be empty
        }

        if (email != null && !email.equals("anonymousUser")) {
            userRepository.findByEmail(email).ifPresent(user -> {
                refreshTokenRepository.deleteByUser(user);
                userLogService.logAction(user.getId(), "LOGOUT", "User logged out (Active session)", ipAddress, userAgent);
            });
        } else if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenRepository.findByToken(refreshToken).ifPresent(token -> {
                User user = token.getUser();
                refreshTokenRepository.delete(token);
                userLogService.logAction(user.getId(), "LOGOUT", "User logged out (Via refresh token)", ipAddress, userAgent);
            });
        }
    }

    public AuthResponse.UserData getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        return buildUserData(user);
    }

    private AuthResponse.UserData buildUserData(User user) {
        Optional<Employee> employee = employeeRepository.findByUserId(user.getId());
        String department = employee.map(Employee::getDepartmentName).orElse(null);

        return new AuthResponse.UserData(
                user.getId(),
                user.getName(),
                "ROLE_" + user.getRole().name(),
                department,
                user.getLastLoginAt() != null ? user.getLastLoginAt().toString() : null
        );
    }
}
