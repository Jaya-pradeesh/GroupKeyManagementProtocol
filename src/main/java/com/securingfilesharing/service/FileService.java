package com.securingfilesharing.service;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.amazonaws.services.s3.model.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client; // Use v2 SDK
import software.amazon.awssdk.services.s3.model.*;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.UUID;

@Service
public class FileService {
    @Value("${aws.s3.bucket}")
    private String bucketName;

    private final S3Client s3Client = S3Client.builder()
            .region(software.amazon.awssdk.regions.Region.US_EAST_1) // Configure via props
            .build();

    private final CryptoService cryptoService;
    private final KeyManagementService keyService;
    private final Repository repository;

    public FileService(CryptoService cryptoService, KeyManagementService keyService, Repository repository) {
        this.cryptoService = cryptoService;
        this.keyService = keyService;
        this.repository = repository;
    }
    @Autowired
    public FileService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    public String uploadFile(String fileContent, String userId, String groupId) throws Exception {
        Group group = repository.getGroup(groupId);
        if (!isAuthorized(userId, group)) {
            throw new SecurityException("Unauthorized upload");
        }

        byte[] fileBytes = fileContent.getBytes(StandardCharsets.UTF_8);
        SecretKey aesKey = keyService.createAesKey(group.getEncryptionKey());
        byte[] encryptedBytes = cryptoService.encryptFile(fileBytes, aesKey);

        // Generate checksum (SHA-256)
        String checksum = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(fileBytes));

        String fileId = UUID.randomUUID().toString();
        String s3Key = "groups/" + groupId + "/" + fileId + ".enc";

        // Upload to S3 with metadata
        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .metadata(Map.of("owner", userId, "group", groupId, "checksum", checksum))
                .build();

        s3Client.putObject(putRequest, RequestBody.fromBytes(encryptedBytes));

        // Save metadata (in prod, use DB)
        // For demo, log it

        return fileId;
    }

    public String downloadFile(String fileId, String userId, String groupId, boolean hasKey) throws Exception {
        Group group = repository.getGroup(groupId);
        if (!isAuthorized(userId, group)) {
            logUnauthorized("Download attempt by unauthorized user: " + userId, group.getAdminId());
            return "Access Denied: Unauthorized"; // Or return encrypted as "random text"
        }

        String s3Key = "groups/" + groupId + "/" + fileId + ".enc";
        GetObjectRequest getRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .build();

        software.amazon.awssdk.services.s3.model.GetObjectResponse response = s3Client.getObject(getRequest);
        byte[] encryptedBytes = response.body().readAllBytes(); // Simplified; use InputStream in prod

        if (hasKey && userId.equals(getOwnerFromMetadata(s3Key))) { // Simulate key possession
            SecretKey aesKey = keyService.createAesKey(group.getEncryptionKey());
            byte[] decrypted = cryptoService.decryptFile(encryptedBytes, aesKey);
            return new String(decrypted, StandardCharsets.UTF_8);
        } else {
            // Return encrypted as "random text" (base64 for readability)
            logUnauthorized("Decrypt attempt without key by: " + userId, group.getAdminId());
            return Base64.getEncoder().encodeToString(encryptedBytes); // Looks like gibberish
        }
    }

    public boolean editFile(String fileId, String newContent, String userId, String groupId) throws Exception {
        // Download, check owner, re-encrypt, re-upload
        String currentOwner = getOwnerFromMetadata("groups/" + groupId + "/" + fileId + ".enc");
        if (!userId.equals(currentOwner)) {
            logUnauthorized("Edit attempt by non-owner: " + userId, getGroup(groupId).getAdminId());
            return false;
        }
        // Proceed with upload logic (re-upload as new version)
        uploadFile(newContent, userId, groupId); // S3 versioning handles "edit"
        return true;
    }

    private boolean isAuthorized(String userId, Group group) {
        return group.getAdminId().equals(userId) || group.getMembers().contains(userId);
    }

    private String getOwnerFromMetadata(String s3Key) {
        // Fetch metadata from S3
        HeadObjectRequest headRequest = HeadObjectRequest.builder().bucket(bucketName).key(s3Key).build();
        HeadObjectResponse headResponse = s3Client.headObject(headRequest);
        return headResponse.metadata().get("owner");
    }

    private void logUnauthorized(String event, String id, String type) {
        if ("group".equalsIgnoreCase(type)) {
            // Notify group violation
            notificationService.sendViolationAlert(id, "unknown", event);
        } else if ("admin".equalsIgnoreCase(type)) {
            // Log event and notify admin
            String eventId = UUID.randomUUID().toString();
            repository.addAuditLog(eventId, event + " - Notify admin: " + id);
            // In prod: Send email via AWS SES or JavaMail
            System.out.println("Notification to admin " + id + ": " + event);
        } else {
            throw new IllegalArgumentException("Unknown log type: " + type);
        }
    }

}