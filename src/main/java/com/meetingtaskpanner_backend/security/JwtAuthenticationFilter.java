package com.meetingtaskpanner_backend.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtUtils jwtUtils, UserDetailsService userDetailsService) {
        this.jwtUtils = jwtUtils;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        log.debug("JWT filter reached: method={} path={}", request.getMethod(), request.getRequestURI());

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            authenticate(authHeader.substring(7), request);
        } else {
            String queryToken = request.getParameter("token");
            if (queryToken != null) authenticate(queryToken, request);

            // Accept the legacy JWT name and the canonical JWT_TOKEN name.
            // Browsers may send stale or duplicate cookies first, so validate
            // every candidate until one succeeds.
            boolean hasJwtCookie = false;
            if (SecurityContextHolder.getContext().getAuthentication() == null
                    && request.getCookies() != null) {
                for (Cookie cookie : request.getCookies()) {
                    if ("JWT".equals(cookie.getName()) || "JWT_TOKEN".equals(cookie.getName())) {
                        hasJwtCookie = true;
                        if (authenticate(cookie.getValue(), request)) {
                            break;
                        }
                    }
                }
            }
            if (queryToken == null && !hasJwtCookie) {
                log.warn("JWT authentication failed: method={} path={} category={} exceptionClass={}",
                        request.getMethod(), request.getRequestURI(), "Missing token", "none");
            }
        }
        filterChain.doFilter(request, response);
    }

    private boolean authenticate(String jwt, HttpServletRequest request) {
        if (jwt == null || jwt.isBlank()) {
            log.warn("JWT authentication failed: method={} path={} category={} exceptionClass={}",
                    request.getMethod(), request.getRequestURI(), "Malformed token", "none");
            return false;
        }
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            return SecurityContextHolder.getContext().getAuthentication() != null;
        }

        final String userEmail;
        try {
            userEmail = jwtUtils.extractUsername(jwt);
        } catch (ExpiredJwtException ex) {
            logFailure(request, "Expired token", ex);
            return false;
        } catch (SignatureException ex) {
            logFailure(request, "Invalid signature", ex);
            return false;
        } catch (MalformedJwtException | UnsupportedJwtException | IllegalArgumentException ex) {
            logFailure(request, "Malformed token", ex);
            return false;
        } catch (JwtException ex) {
            logFailure(request, "Other validation failure", ex);
            return false;
        } catch (Exception ex) {
            logFailure(request, "Other validation failure", ex);
            return false;
        }

        final UserDetails userDetails;
        try {
            userDetails = userDetailsService.loadUserByUsername(userEmail);
        } catch (UsernameNotFoundException ex) {
            logFailure(request, "User lookup failure", ex);
            return false;
        } catch (Exception ex) {
            logFailure(request, "User lookup failure", ex);
            return false;
        }

        try {
            if (!jwtUtils.validateToken(jwt, userDetails)) {
                log.warn("JWT authentication failed: method={} path={} category={} exceptionClass={}",
                        request.getMethod(), request.getRequestURI(), "Other validation failure", "none");
                return false;
            }

            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities());
            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authToken);
            return true;
        } catch (ExpiredJwtException ex) {
            logFailure(request, "Expired token", ex);
            return false;
        } catch (SignatureException ex) {
            logFailure(request, "Invalid signature", ex);
            return false;
        } catch (MalformedJwtException | UnsupportedJwtException | IllegalArgumentException ex) {
            logFailure(request, "Malformed token", ex);
            return false;
        } catch (JwtException ex) {
            logFailure(request, "Other validation failure", ex);
            return false;
        } catch (Exception ex) {
            logFailure(request, "Other validation failure", ex);
            return false;
        }
    }

    private void logFailure(HttpServletRequest request, String category, Exception exception) {
        log.warn("JWT authentication failed: method={} path={} category={} exceptionClass={}",
                request.getMethod(), request.getRequestURI(), category, exception.getClass().getSimpleName());
    }
}
