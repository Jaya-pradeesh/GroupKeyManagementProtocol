package com.securefilesharing.service;

import com.securefilesharing.model.Group;
import com.securefilesharing.model.User;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class Repository {
    private Map<String, User> users = new ConcurrentHashMap<>();
    private Map<String, Group> groups = new ConcurrentHashMap<>();
    private Map<String, String> auditLogs = new ConcurrentHashMap<>(); // Key: eventId, Value: log

    public void addUser (User user) { users.put(user.getId(), user); }
    public User getUser (String id) { return users.get(id); }
    public void addGroup(Group group) { groups.put(group.getId(), group); }
    public Group getGroup(String id) { return groups.get(id); }
    public void addAuditLog(String eventId, String log) { auditLogs.put(eventId, log); }
    public Map<String, String> getAuditLogs() { return auditLogs; }
    // Add methods for members, etc.
}