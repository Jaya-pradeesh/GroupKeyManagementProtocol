package com.securefilesharing.model;

import lombok.Data;

@Data
public class FileMetadata {
    private String id;
    private String ownerId;
    private String groupId;
    private String checksum; // SHA-256 for integrity
}