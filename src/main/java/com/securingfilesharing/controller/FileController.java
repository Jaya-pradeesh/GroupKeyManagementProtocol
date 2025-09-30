package com.securefilesharing.controller;

import com.securefilesharing.service.FileService;
import com.securefilesharing.service.GroupService;
import com.securefilesharing.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/files")
public class FileController {
    private final FileService fileService;
    private final GroupService groupService;
    private final NotificationService notificationService;

    public FileController(FileService fileService, GroupService groupService, NotificationService notificationService) {
        this.fileService = fileService;
        this.groupService = groupService;
        this.notificationService = notificationService;
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadFile(@RequestBody Map<String, String> request) {
        try {
            String fileContent = request.get("content");
            String userId = request.get("userId");
            String groupId = request.get("groupId");
            String fileId = fileService.uploadFile(fileContent, userId, groupId);
            return ResponseEntity.ok(Map.of("success", true, "fileId", fileId));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/download/{fileId}")
    public ResponseEntity<Map<String, String>> downloadFile(@PathVariable String fileId,
                                                            @RequestParam String userId,
                                                            @RequestParam String groupId,
                                                            @RequestParam boolean hasKey) {
        try {
            String content = fileService.downloadFile(fileId, userId, groupId, hasKey);
            return ResponseEntity.ok(Map.of("content", content));
        } catch (Exception e) {
            // Log unauthorized
            notificationService.sendViolationAlert(groupId, userId, "unauthorized download");
            return ResponseEntity.badRequest().body(Map.of("error", "Access denied"));
        }
    }

    @PutMapping("/edit/{fileId}")
    public ResponseEntity<Map<String, Boolean>> editFile(@PathVariable String fileId,
                                                         @RequestBody Map<String, String> request) {
        try {
            String newContent = request.get("newContent");
            String userId = request.get("userId");
            String groupId = request.get("groupId");
            boolean success = fileService.editFile(fileId, newContent, userId, groupId);
            if (!success) {
                notificationService.sendViolationAlert(groupId, userId, "unauthorized edit");
            }
            return ResponseEntity.ok(Map.of("success", success));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/audit/{groupId}")
    public ResponseEntity<Map<String, String>> getAuditLogs(@PathVariable String groupId,
                                                            @RequestParam String adminId) {
        // Verify admin (simplified)
        if (groupService.getGroup(groupId, adminId) != null) {
            return ResponseEntity.ok(Map.of("logs", notificationService.getAuditLogsForAdmin(adminId)));
        }
        return ResponseEntity.unauthorized().build();
    }
}