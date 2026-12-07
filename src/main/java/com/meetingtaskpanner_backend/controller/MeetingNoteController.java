package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.dto.ApiResponse;
import com.meetingtaskpanner_backend.dto.MeetingNoteDTO;
import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.service.MeetingNoteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/meeting-notes")
public class MeetingNoteController {

    private final MeetingNoteService meetingNoteService;

    public MeetingNoteController(MeetingNoteService meetingNoteService) {
        this.meetingNoteService = meetingNoteService;
    }

    @PostMapping("/meeting/{meetingId}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<MeetingNoteDTO> createNote(@PathVariable Long meetingId, @RequestBody MeetingNoteDTO request) {
        return ResponseEntity.ok(meetingNoteService.createNote(meetingId, request));
    }

    @GetMapping("/meeting/{meetingId}")
    public ResponseEntity<ApiResponse<PagedResponseDTO<MeetingNoteDTO>>> getNotesByMeeting(
            @PathVariable Long meetingId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "Meeting notes fetched successfully",
                meetingNoteService.getNotesByMeeting(meetingId, page, size)
        ));
    }

    @PostMapping("/meeting/{meetingId}/carry-forward")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<ApiResponse<List<MeetingNoteDTO>>> carryForwardNotes(@PathVariable Long meetingId, @RequestBody Map<String, List<Long>> request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Notes carried forward successfully",
                meetingNoteService.carryForwardNotes(meetingId, request.get("noteIds"))
        ));
    }
}
