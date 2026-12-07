
package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.entity.EmployeeLeave;
import com.meetingtaskpanner_backend.service.LeaveService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    // Employee applies for leave.
    @PostMapping
    public ResponseEntity<EmployeeLeave> applyLeave(
            @RequestBody EmployeeLeave leave) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(leaveService.applyLeave(leave));
    }

    // Employee views their own leave requests.
    @GetMapping("/my")
    public ResponseEntity<List<EmployeeLeave>> getMyLeaves() {
        return ResponseEntity.ok(leaveService.getMyLeaves());
    }

    // Management views all leave requests.
    @GetMapping
    public ResponseEntity<List<EmployeeLeave>> getAllLeaves() {
        return ResponseEntity.ok(leaveService.getAllLeaves());
    }

    // Management views pending requests.
    @GetMapping("/pending")
    public ResponseEntity<List<EmployeeLeave>> getPendingLeaves() {
        return ResponseEntity.ok(leaveService.getPendingLeaves());
    }

    // Approve a leave request.
    @PutMapping("/{leaveId}/approve")
    public ResponseEntity<EmployeeLeave> approveLeave(
            @PathVariable Long leaveId) {

        return ResponseEntity.ok(
                leaveService.approveLeave(leaveId));
    }

    // Reject a leave request.
    @PutMapping("/{leaveId}/reject")
    public ResponseEntity<EmployeeLeave> rejectLeave(
            @PathVariable Long leaveId) {

        return ResponseEntity.ok(
                leaveService.rejectLeave(leaveId));
    }
}
