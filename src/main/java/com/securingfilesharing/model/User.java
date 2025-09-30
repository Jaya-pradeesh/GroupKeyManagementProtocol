package com.securefilesharing.model;

import lombok.Data;

@Data
public class User {
    private String id;
    private String name;
    private String email; // For notifications
    private String groupKey; // Stored per user (in production, encrypt this)
}