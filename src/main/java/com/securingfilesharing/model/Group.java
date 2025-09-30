package com.securefilesharing.model;

import lombok.Data;
import java.util.Set;

@Data
public class Group {
    private String id;
    private String name;
    private String adminId;
    private Set<String> members; // User IDs
    private byte[] encryptionKey; // AES key
}