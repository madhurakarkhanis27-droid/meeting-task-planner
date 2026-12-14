package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.dto.AuthResponse;
import com.meetingtaskpanner_backend.dto.LoginRequest;
import com.meetingtaskpanner_backend.exception.TokenRefreshException;
import com.meetingtaskpanner_backend.service.AuthService;
import com.meetingtaskpanner_backend.util.IpAddressUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Endpoints for user login, logout, and token refresh")
public class AuthController {

    private final AuthService authService;

    @Value("${app.jwtExpirationMs:900000}")
    private long jwtExpirationMs;

    @Value("${app.jwtRefreshExpirationMs:604800000}")
    private long refreshTokenExpirationMs;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "User Login", description = "Authenticates user and returns JWT token in cookie")
    public ResponseEntity<AuthResponse.UserData> login(@Valid @RequestBody LoginRequest request,
                                                       HttpServletRequest httpRequest,
                                                       HttpServletResponse httpResponse) {
        String ipAddress = IpAddressUtils.resolveClientIp(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");
        
        AuthResponse authResponse = authService.login(request, ipAddress, userAgent);
        
        setAuthCookies(httpResponse, authResponse, httpRequest.isSecure());
        
        return ResponseEntity.ok(authResponse.getUser());
    }

    @PostMapping("/refreshtoken")
    @Operation(summary = "Refresh JWT Token", description = "Uses refresh token cookie to issue a new JWT access token")
    public ResponseEntity<AuthResponse.UserData> refreshToken(@CookieValue(value = "REFRESH_TOKEN", required = false) String refreshToken,
                                                              HttpServletRequest httpRequest,
                                                              HttpServletResponse httpResponse) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new TokenRefreshException("missing", "Refresh token cookie is missing");
        }

        AuthResponse authResponse = authService.refreshToken(refreshToken);
        setAuthCookies(httpResponse, authResponse, httpRequest.isSecure());
        return ResponseEntity.ok(authResponse.getUser());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(value = "REFRESH_TOKEN", required = false) String refreshToken,
                                       HttpServletRequest httpRequest, 
                                       HttpServletResponse httpResponse) {
        String ipAddress = IpAddressUtils.resolveClientIp(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");
        authService.logout(refreshToken, ipAddress, userAgent);

        clearAuthCookies(httpResponse, httpRequest.isSecure());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Get Current User", description = "Returns details of the currently authenticated user")
    public ResponseEntity<AuthResponse.UserData> getCurrentUser() {
        return ResponseEntity.ok(authService.getCurrentUser());
    }

    private void setAuthCookies(HttpServletResponse response, AuthResponse authResponse, boolean isSecure) {
        // Set Access Token Cookie (Short-lived)
        long jwtMaxAge = jwtExpirationMs / 1000;
        StringBuilder jwtCookie = new StringBuilder();
        jwtCookie.append("JWT_TOKEN=").append(authResponse.getToken())
                 .append("; Path=/; HttpOnly; Max-Age=").append(jwtMaxAge)
                 .append("; SameSite=Strict");
        if (isSecure) jwtCookie.append("; Secure");
        response.addHeader("Set-Cookie", jwtCookie.toString());

        // Set Refresh Token Cookie (Long-lived)
        long refreshMaxAge = refreshTokenExpirationMs / 1000;
        StringBuilder refreshCookie = new StringBuilder();
        refreshCookie.append("REFRESH_TOKEN=").append(authResponse.getRefreshToken())
                     .append("; Path=/api/auth; HttpOnly; Max-Age=").append(refreshMaxAge)
                     .append("; SameSite=Strict");
        if (isSecure) refreshCookie.append("; Secure");
        response.addHeader("Set-Cookie", refreshCookie.toString());
    }

    private void clearAuthCookies(HttpServletResponse response, boolean isSecure) {
        StringBuilder jwtCookie = new StringBuilder();
        jwtCookie.append("JWT_TOKEN=; Path=/; HttpOnly; Max-Age=0; SameSite=Strict");
        if (isSecure) jwtCookie.append("; Secure");
        response.addHeader("Set-Cookie", jwtCookie.toString());

        StringBuilder legacyJwtCookie = new StringBuilder();
        legacyJwtCookie.append("JWT=; Path=/; HttpOnly; Max-Age=0; SameSite=Strict");
        if (isSecure) legacyJwtCookie.append("; Secure");
        response.addHeader("Set-Cookie", legacyJwtCookie.toString());

        StringBuilder refreshCookie = new StringBuilder();
        refreshCookie.append("REFRESH_TOKEN=; Path=/api/auth; HttpOnly; Max-Age=0; SameSite=Strict");
        if (isSecure) refreshCookie.append("; Secure");
        response.addHeader("Set-Cookie", refreshCookie.toString());
    }
}
