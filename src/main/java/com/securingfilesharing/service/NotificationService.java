package com.securefilesharing.service;

import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
public class NotificationService {
    private final Repository repository;
    private final GroupService groupService;

    public NotificationService(Repository repository, GroupService groupService) {
        this.repository = repository;
        this.groupService = groupService;
    }

    public void sendViolationAlert(String groupId, String violatorId, String action) {
        String eventId = UUID.randomUUID().toString();
        String logMessage = "Violation in group " + groupId + ": User " + violatorId + " attempted " + action;
        repository.addAuditLog(eventId, logMessage);
        groupService.notifyAdminOfViolation(groupId, logMessage);
        // In prod: Integrate with email (e.g., Spring Mail) or AWS SNS
    }

    public String getAuditLogsForAdmin(String adminId) {
        // Return logs filtered by admin's groups (simplified)
        return repository.getAuditLogs().toString();
    }
}