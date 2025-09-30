package com.securefilesharing.service;

import com.securefilesharing.model.Group;
import com.securefilesharing.model.User;
import org.springframework.stereotype.Service;
import java.util.Set;
import java.util.UUID;

@Service
public class GroupService {
    private final Repository repository;
    private final KeyManagementService keyManagementService;

    public GroupService(Repository repository, KeyManagementService keyManagementService) {
        this.repository = repository;
        this.keyManagementService = keyManagementService;
    }

    // Create a new group with admin and generate key
    public Group createGroup(String adminId, String groupName, String secret) throws Exception {
        String groupId = UUID.randomUUID().toString();
        Group group = new Group();
        group.setId(groupId);
        group.setName(groupName);
        group.setAdminId(adminId);
        group.setMembers(Set.of(adminId)); // Admin is initial member
        group.setEncryptionKey(keyManagementService.generateGroupKey(groupId, secret)); // Generate AES key

        // Add admin to users if not exists (demo)
        User admin = repository.getUser (adminId);
        if (admin == null) {
            admin = new User();
            admin.setId(adminId);
            admin.setName("Admin User");
            admin.setEmail("admin@example.com");
            admin.setGroupKey(new String(group.getEncryptionKey())); // Store key (insecure for demo; use secure storage)
            repository.addUser (admin);
        } else {
            admin.setGroupKey(new String(group.getEncryptionKey()));
        }

        repository.addGroup(group);
        return group;
    }

    // Add a member to the group (only admin can do this)
    public boolean addMember(String groupId, String adminId, String newMemberId, String newMemberName, String newMemberEmail) {
        Group group = repository.getGroup(groupId);
        if (group == null || !group.getAdminId().equals(adminId)) {
            return false; // Unauthorized
        }

        User newMember = new User();
        newMember.setId(newMemberId);
        newMember.setName(newMemberName);
        newMember.setEmail(newMemberEmail);
        newMember.setGroupKey(new String(group.getEncryptionKey())); // Distribute key securely in prod (e.g., encrypted email)
        repository.addUser (newMember);

        group.getMembers().add(newMemberId);
        repository.addGroup(group); // Update
        return true;
    }

    // Remove a member (only admin)
    public boolean removeMember(String groupId, String adminId, String memberId) {
        Group group = repository.getGroup(groupId);
        if (group == null || !group.getAdminId().equals(adminId)) {
            return false;
        }

        if (group.getMembers().contains(memberId)) {
            group.getMembers().remove(memberId);
            // Revoke key access (in prod, invalidate key or use revocation list)
            User member = repository.getUser (memberId);
            if (member != null) {
                member.setGroupKey(null); // Revoke
            }
            repository.addGroup(group);
            return true;
        }
        return false;
    }

    // Get group details (for authorized users only; add auth check in controller)
    public Group getGroup(String groupId, String userId) {
        Group group = repository.getGroup(groupId);
        if (group != null && (group.getAdminId().equals(userId) || group.getMembers().contains(userId))) {
            return group;
        }
        return null; // Unauthorized
    }

    // Notify admin of violations (integrates with audit logs)
    public void notifyAdminOfViolation(String groupId, String eventDescription) {
        Group group = repository.getGroup(groupId);
        if (group != null) {
            String adminEmail = repository.getUser (group.getAdminId()).getEmail();
            // Log for now; extend to real notification
            System.out.println("ALERT to Admin (" + adminEmail + "): " + eventDescription);
            // In prod: Use JavaMailSender or AWS SES
        }
    }
}