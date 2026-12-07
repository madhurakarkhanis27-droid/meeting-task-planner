package com.meetingtaskpanner_backend.controller;

import com.meetingtaskpanner_backend.dto.ApiResponse;
import com.meetingtaskpanner_backend.dto.AttachmentDTO;
import com.meetingtaskpanner_backend.dto.PagedResponseDTO;
import com.meetingtaskpanner_backend.entity.Attachment;
import com.meetingtaskpanner_backend.service.FileService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.io.IOException;

@RestController
@RequestMapping("/api/attachments")
@Tag(name = "Attachment Management", description = "Endpoints for uploading and downloading files associated with meetings and tasks")
public class AttachmentController {

    private final FileService fileService;

    public AttachmentController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping("/meeting/{meetingId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Upload meeting file", description = "Upload a document or image associated with a specific meeting")
    public ResponseEntity<AttachmentDTO> uploadMeetingFile(@PathVariable Long meetingId, @RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(fileService.uploadFileForMeeting(meetingId, file));
    }

    @PostMapping("/task/{taskId}")
    @PreAuthorize("hasAnyRole('ORGANIZER','EMPLOYEE')")
    @Operation(summary = "Upload task file", description = "Upload a document or image associated with a specific task")
    public ResponseEntity<AttachmentDTO> uploadTaskFile(@PathVariable Long taskId, @RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(fileService.uploadFileForTask(taskId, file));
    }

    @GetMapping("/meeting/{meetingId}")
    @Operation(summary = "Get meeting attachments", description = "Fetch a paginated list of attachments for a specific meeting")
    public ResponseEntity<ApiResponse<PagedResponseDTO<AttachmentDTO>>> getMeetingAttachments(
            @PathVariable Long meetingId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "Attachments fetched successfully",
                fileService.getAttachmentsByMeeting(meetingId, page, size)
        ));
    }

    @GetMapping("/task/{taskId}")
    @Operation(summary = "Get task attachments", description = "Fetch a paginated list of attachments for a specific task")
    public ResponseEntity<ApiResponse<PagedResponseDTO<AttachmentDTO>>> getTaskAttachments(
            @PathVariable Long taskId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "Attachments fetched successfully",
                fileService.getAttachmentsByTask(taskId, page, size)
        ));
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "Download file", description = "Download an attachment by its ID")
    public ResponseEntity<byte[]> downloadFile(@PathVariable Long id) {
        Attachment attachment = fileService.getAttachment(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + attachment.getFileName() + "\"")
                .contentType(MediaType.parseMediaType(attachment.getFileType()))
                .body(attachment.getData());
    }

    @GetMapping("/{id}/view")
    @Operation(summary = "View file", description = "Open an attachment by its ID in the browser when supported")
    public ResponseEntity<byte[]> viewFile(@PathVariable Long id) {
        Attachment attachment = fileService.getAttachment(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + attachment.getFileName() + "\"")
                .contentType(MediaType.parseMediaType(attachment.getFileType()))
                .body(attachment.getData());
    }
}
