package com.securefilesharing.controller;

import com.securefilesharing.model.Group;
import com.securefilesharing.service.GroupService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/groups")
public class GroupController {
    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createGroup(@RequestBody Map<String, String> request) {
        try {
            String adminId = request.get("adminId");
            String groupName = request.get("groupName");
            String secret = request.get("secret"); // For key gen
            Group group = groupService.createGroup(adminId, groupName, secret);
            return ResponseEntity.ok(Map.of("success", true, "groupId", group.getId()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{groupId}/addMember")
    public ResponseEntity<Map<String, Boolean>> addMember(@PathVariable String groupId,
                                                          @RequestBody Map<String, String> request) {
        String adminId = request.get("adminId");
        String newMemberId = request.get("newMemberId");
        String newMemberName = request.get("newMemberName");
        String newMemberEmail = request.get("newMemberEmail");
        boolean success = groupService.addMember(groupId, adminId, newMemberId, newMemberName, newMemberEmail);
        return ResponseEntity.ok(Map.of("success", success));
    }

    @DeleteMapping("/{groupId}/removeMember/{memberId}")
    public ResponseEntity<Map<String, Boolean>> removeMember(@PathVariable String groupId,
                                                             @PathVariable String memberId,
                                                             @RequestBody Map<String, String> request) {
        String adminId = request.get("adminId");
        boolean success = groupService.removeMember(groupId, adminId, memberId);
        return ResponseEntity.ok(Map.of("success", success));
    }

    @GetMapping("/{groupId}")
    public ResponseEntity<Group> getGroup(@PathVariable String groupId, @RequestParam String userId) {
        Group group = groupService.getGroup(groupId, userId);
        return group != null ? ResponseEntity.ok(group) : ResponseEntity.notFound().build();
    }
}