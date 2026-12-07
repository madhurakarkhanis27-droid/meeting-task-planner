package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.dto.AttachmentDTO;
import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.entity.Attachment;
import com.meetingtaskpanner_backend.entity.Meeting;
import com.meetingtaskpanner_backend.entity.Task;
import com.meetingtaskpanner_backend.repository.*;
import com.meetingtaskpanner_backend.exception.ResourceNotFoundException;
import com.meetingtaskpanner_backend.util.PageMapper;
import com.meetingtaskpanner_backend.util.PaginationUtils;
import com.meetingtaskpanner_backend.util.SecurityUtils;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FileService {

    private final AttachmentRepository attachmentRepository;
    private final MeetingRepository meetingRepository;
    private final TaskRepository taskRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;
    private final TaskAssignedUserRepository taskAssignedUserRepository;
    private final SecurityUtils securityUtils;

    public FileService(AttachmentRepository attachmentRepository,
                       MeetingRepository meetingRepository,
                       TaskRepository taskRepository,
                       MeetingParticipantRepository meetingParticipantRepository,
                       TaskAssignedUserRepository taskAssignedUserRepository,
                       SecurityUtils securityUtils) {
        this.attachmentRepository = attachmentRepository;
        this.meetingRepository = meetingRepository;
        this.taskRepository = taskRepository;
        this.meetingParticipantRepository = meetingParticipantRepository;
        this.taskAssignedUserRepository = taskAssignedUserRepository;
        this.securityUtils = securityUtils;
    }

    @Transactional
    public AttachmentDTO uploadFileForMeeting(Long meetingId, MultipartFile file) throws IOException {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting not found"));

        // Check if organizer or participant
        Long currentUserId = securityUtils.getCurrentUserId();
        boolean isOrganizer = meeting.getUserId().equals(currentUserId);
        boolean isParticipant = meetingParticipantRepository.findByMeetingIdAndUserId(meetingId, currentUserId).isPresent();

        if (!securityUtils.isCollector() && !isOrganizer && !isParticipant) {
            throw new AccessDeniedException("Unauthorized: You are not a participant or organizer of this meeting");
        }

        Attachment attachment = new Attachment();
        attachment.setFileName(file.getOriginalFilename());
        attachment.setFileType(file.getContentType());
        attachment.setData(file.getBytes());
        attachment.setFileSize(file.getSize());
        attachment.setMeetingId(meetingId);
        attachment.setUploadedAt(LocalDateTime.now());
        attachment.setUploadedBy(securityUtils.getCurrentUser().map(u -> u.getName()).orElse("SYSTEM"));

        Attachment saved = attachmentRepository.save(attachment);
        return mapToDTO(saved);
    }

    @Transactional
    public AttachmentDTO uploadFileForTask(Long taskId, MultipartFile file) throws IOException {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));

        // Check if organizer of the meeting or assigned user
        Long currentUserId = securityUtils.getCurrentUserId();
        Meeting meeting = meetingRepository.findById(task.getMeetingId()).orElseThrow();
        boolean isOrganizer = meeting.getUserId().equals(currentUserId);
        boolean isAssigned = taskAssignedUserRepository.findByTaskIdAndUserId(taskId, currentUserId).isPresent();

        if (!securityUtils.isCollector() && !isOrganizer && !isAssigned) {
            throw new AccessDeniedException("Unauthorized: You are not assigned to this task or the meeting organizer");
        }

        Attachment attachment = new Attachment();
        attachment.setFileName(file.getOriginalFilename());
        attachment.setFileType(file.getContentType());
        attachment.setData(file.getBytes());
        attachment.setFileSize(file.getSize());
        attachment.setTaskId(taskId);
        attachment.setUploadedAt(LocalDateTime.now());
        attachment.setUploadedBy(securityUtils.getCurrentUser().map(u -> u.getName()).orElse("SYSTEM"));

        Attachment saved = attachmentRepository.save(attachment);
        return mapToDTO(saved);
    }

    public List<AttachmentDTO> getAttachmentsByMeeting(Long meetingId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting not found"));

        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        boolean isOrganizer = meeting.getUserId().equals(currentUserId);
        boolean isParticipant = meetingParticipantRepository.findByMeetingIdAndUserId(meetingId, currentUserId).isPresent();

        if (!securityUtils.isCollector() && !isOrganizer && !isParticipant) {
            throw new AccessDeniedException("Unauthorized: You do not have access to this meeting's attachments");
        }

        return attachmentRepository.findByMeetingId(meetingId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public PagedResponseDTO<AttachmentDTO> getAttachmentsByMeeting(Long meetingId, int page, int size) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting not found"));

        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        boolean isOrganizer = meeting.getUserId().equals(currentUserId);
        boolean isParticipant = meetingParticipantRepository.findByMeetingIdAndUserId(meetingId, currentUserId).isPresent();

        if (!securityUtils.isCollector() && !isOrganizer && !isParticipant) {
            throw new AccessDeniedException("Unauthorized: You do not have access to this meeting's attachments");
        }

        return PageMapper.toPagedResponse(attachmentRepository.findByMeetingId(
                meetingId,
                PaginationUtils.createPageable(page, size, "uploadedAt", Sort.Direction.DESC)
        ).map(this::mapToDTO));
    }

    public List<AttachmentDTO> getAttachmentsByTask(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));

        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        Meeting meeting = meetingRepository.findById(task.getMeetingId()).orElseThrow();
        boolean isOrganizer = meeting.getUserId().equals(currentUserId);
        boolean isAssigned = taskAssignedUserRepository.findByTaskIdAndUserId(taskId, currentUserId).isPresent();

        if (!securityUtils.isCollector() && !isOrganizer && !isAssigned) {
            throw new AccessDeniedException("Unauthorized: You do not have access to this task's attachments");
        }

        return attachmentRepository.findByTaskId(taskId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public PagedResponseDTO<AttachmentDTO> getAttachmentsByTask(Long taskId, int page, int size) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));

        // Ownership Check
        Long currentUserId = securityUtils.getCurrentUserId();
        Meeting meeting = meetingRepository.findById(task.getMeetingId()).orElseThrow();
        boolean isOrganizer = meeting.getUserId().equals(currentUserId);
        boolean isAssigned = taskAssignedUserRepository.findByTaskIdAndUserId(taskId, currentUserId).isPresent();

        if (!securityUtils.isCollector() && !isOrganizer && !isAssigned) {
            throw new AccessDeniedException("Unauthorized: You do not have access to this task's attachments");
        }

        return PageMapper.toPagedResponse(attachmentRepository.findByTaskId(
                taskId,
                PaginationUtils.createPageable(page, size, "uploadedAt", Sort.Direction.DESC)
        ).map(this::mapToDTO));
    }

    public Attachment getAttachment(Long id) {
        Attachment attachment = attachmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found with id: " + id));

        // Ownership Check for download
        Long currentUserId = securityUtils.getCurrentUserId();
        if (securityUtils.isCollector()) {
            return attachment;
        }

        if (attachment.getMeetingId() != null) {
            Meeting meeting = meetingRepository.findById(attachment.getMeetingId()).orElseThrow();
            boolean isOrganizer = meeting.getUserId().equals(currentUserId);
            boolean isParticipant = meetingParticipantRepository.findByMeetingIdAndUserId(meeting.getId(), currentUserId).isPresent();
            if (!isOrganizer && !isParticipant) {
                throw new AccessDeniedException("Unauthorized: You do not have access to this meeting's attachments");
            }
        } else if (attachment.getTaskId() != null) {
            Task task = taskRepository.findById(attachment.getTaskId()).orElseThrow();
            Meeting meeting = meetingRepository.findById(task.getMeetingId()).orElseThrow();
            boolean isOrganizer = meeting.getUserId().equals(currentUserId);
            boolean isAssigned = taskAssignedUserRepository.findByTaskIdAndUserId(task.getId(), currentUserId).isPresent();
            if (!isOrganizer && !isAssigned) {
                throw new AccessDeniedException("Unauthorized: You do not have access to this task's attachments");
            }
        }

        return attachment;
    }

    private AttachmentDTO mapToDTO(Attachment attachment) {
        AttachmentDTO dto = new AttachmentDTO();
        dto.setId(attachment.getId());
        dto.setFileName(attachment.getFileName());
        dto.setFileType(attachment.getFileType());
        dto.setFileSize(attachment.getFileSize());
        dto.setMeetingId(attachment.getMeetingId());
        dto.setTaskId(attachment.getTaskId());
        dto.setUploadedAt(attachment.getUploadedAt());
        dto.setUploadedBy(attachment.getUploadedBy());
        return dto;
    }
}

