
package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.entity.EmployeeAvailability;
import com.meetingtaskpanner_backend.service.AvailabilityService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/availability")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(
            AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    // Employee sets availability.
    @PostMapping
    public ResponseEntity<EmployeeAvailability> setAvailability(
            @RequestBody EmployeeAvailability availability) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(availabilityService.setAvailability(availability));
    }

    // Employee views their availability.
    @GetMapping("/my")
    public ResponseEntity<List<EmployeeAvailability>> getMyAvailability() {
        return ResponseEntity.ok(
                availabilityService.getMyAvailability());
    }

    // Management views an employee's availability.
    @GetMapping("/employee/{userId}")
    public ResponseEntity<List<EmployeeAvailability>> getEmployeeAvailability(
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                availabilityService.getEmployeeAvailability(userId));
    }

    // Check availability on a particular date.
    @GetMapping("/check")
    public ResponseEntity<Map<String, Boolean>> checkAvailability(
            @RequestParam Long userId,
            @RequestParam LocalDate date) {

        boolean available =
        		availabilityService.checkEmployeeAvailability(userId, date);

        return ResponseEntity.ok(
                Map.of("available", available));
    }
}
