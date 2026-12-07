package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.util.PageMapper;
import com.meetingtaskpanner_backend.util.PaginationUtils;
import com.meetingtaskpanner_backend.repository.MeetingParticipantRepository;
import com.meetingtaskpanner_backend.entity.MeetingStatus;
import com.meetingtaskpanner_backend.exception.MeetingValidationException;
import com.meetingtaskpanner_backend.util.SecurityUtils;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.meetingtaskpanner_backend.dto.MeetingNoteDTO;
import com.meetingtaskpanner_backend.entity.MeetingNote;
import com.meetingtaskpanner_backend.repository.MeetingRepository;
import com.meetingtaskpanner_backend.repository.MeetingNoteRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

@Service
public class MeetingNoteService {

    private final MeetingNoteRepository meetingNoteRepository;
    private final MeetingRepository meetingRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;
    private final SecurityUtils securityUtils;

    public MeetingNoteService(MeetingNoteRepository meetingNoteRepository, 
                              MeetingRepository meetingRepository,
                              MeetingParticipantRepository meetingParticipantRepository,
                              SecurityUtils securityUtils) {
        this.meetingNoteRepository = meetingNoteRepository;
        this.meetingRepository = meetingRepository;
        this.meetingParticipantRepository = meetingParticipantRepository;
        this.securityUtils = securityUtils;
    }

    @Transactional
    public MeetingNoteDTO createNote(Long meetingId, MeetingNoteDTO request) {
        var meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new IllegalArgumentException("Meeting not found with id: " + meetingId));

        // Ownership Check: Only the organizer of the meeting or Collector can add notes
        Long currentUserId = securityUtils.getCurrentUserId();
        if (!securityUtils.isCollector() && !meeting.getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("Unauthorized: You are not the organizer of this meeting");
        }

        if (meeting.getStatus() != MeetingStatus.ONGOING) {
            throw new MeetingValidationException("Meeting notes can be added only after the meeting has started.");
        }

        MeetingNote note = new MeetingNote();
        note.setTitle(request.getTitle() != null ? request.getTitle() : "Untitled Note");
        note.setContent(request.getContent() != null ? request.getContent() : "");
        String department = request.getDepartment();
        note.setDepartment(department != null && !department.isBlank() ? department : meeting.getDepartmentName());
        note.setMeetingId(meetingId);
        
        if (request.getTaskId() != null) {
            note.setTaskId(request.getTaskId());
        }

        MeetingNote savedNote = meetingNoteRepository.save(note);
        return mapToDTO(savedNote);
    }

    public List<MeetingNoteDTO> getNotesByMeeting(Long meetingId) {
        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        var meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new IllegalArgumentException("Meeting not found with id: " + meetingId));

        boolean isOrganizer = meeting.getUserId().equals(currentUserId);
        boolean isParticipant = meetingParticipantRepository.findByMeetingIdAndUserId(meetingId, currentUserId).isPresent();

        if (!securityUtils.isCollector() && !isOrganizer && !isParticipant) {
            throw new AccessDeniedException("Unauthorized: You are not a participant or organizer of this meeting");
        }

        return meetingNoteRepository.findByMeetingId(meetingId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public PagedResponseDTO<MeetingNoteDTO> getNotesByMeeting(Long meetingId, int page, int size) {
        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        var meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new IllegalArgumentException("Meeting not found with id: " + meetingId));

        boolean isOrganizer = meeting.getUserId().equals(currentUserId);
        boolean isParticipant = meetingParticipantRepository.findByMeetingIdAndUserId(meetingId, currentUserId).isPresent();

        if (!securityUtils.isCollector() && !isOrganizer && !isParticipant) {
            throw new AccessDeniedException("Unauthorized: You are not a participant or organizer of this meeting");
        }

        return PageMapper.toPagedResponse(meetingNoteRepository.findByMeetingId(
                meetingId,
                PaginationUtils.createPageable(page, size, "createdAt", Sort.Direction.DESC)
        ).map(this::mapToDTO));
    }

    @Transactional
    public List<MeetingNoteDTO> carryForwardNotes(Long meetingId, List<Long> noteIds) {
        if (noteIds == null || noteIds.isEmpty()) {
            return new ArrayList<>();
        }

        var meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new IllegalArgumentException("Meeting not found with id: " + meetingId));

        // Ownership Check: Only the organizer of the target meeting or Collector
        Long currentUserId = securityUtils.getCurrentUserId();
        if (!securityUtils.isCollector() && !meeting.getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("Unauthorized: You are not the organizer of the target meeting");
        }

        List<MeetingNote> previousNotes = meetingNoteRepository.findAllById(noteIds);
        
        List<MeetingNote> carriedNotes = previousNotes.stream().map(prev -> {
            MeetingNote newNote = new MeetingNote();
            newNote.setTitle(prev.getTitle());
            newNote.setContent(prev.getContent());
            newNote.setDepartment(prev.getDepartment());
            newNote.setMeetingId(meetingId);
            newNote.setCreatedBy(securityUtils.getCurrentUser().map(u -> u.getName()).orElse("SYSTEM"));
            return newNote;
        }).collect(Collectors.toList());

        List<MeetingNote> savedNotes = meetingNoteRepository.saveAll(carriedNotes);
        
        return savedNotes.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private MeetingNoteDTO mapToDTO(MeetingNote note) {
        MeetingNoteDTO dto = new MeetingNoteDTO();
        dto.setId(note.getId());
        dto.setTitle(note.getTitle());
        dto.setContent(note.getContent());
        dto.setDepartment(note.getDepartment());
        dto.setTaskId(note.getTaskId());
        dto.setCreatedAt(note.getCreatedAt() != null ? note.getCreatedAt().toString() : LocalDateTime.now().toString());
        dto.setCreatedBy(note.getCreatedBy() != null ? note.getCreatedBy() : "Unknown");
        return dto;
    }
}
