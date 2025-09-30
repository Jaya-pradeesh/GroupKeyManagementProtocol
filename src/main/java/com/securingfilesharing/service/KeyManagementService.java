package com.securefilesharing.service;

import org.springframework.stereotype.Service;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Service
public class KeyManagementService {
    public byte[] generateGroupKey(String groupId, String secret) throws Exception {
        // Use SHA-256 for secure hash
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        byte[] hash = sha.digest((groupId + secret).getBytes());

        // Fallback MD5 (for your req, but insecure—use only for demo)
        MessageDigest md5 = MessageDigest.getInstance("MD5");
        byte[] md5Hash = md5.digest(hash);

        // Derive AES-256 key from hash (truncate/pad to 32 bytes)
        byte[] keyBytes = new byte[32];
        System.arraycopy(md5Hash, 0, keyBytes, 0, Math.min(md5Hash.length, 32));
        return keyBytes;
    }

    public SecretKey createAesKey(byte[] keyBytes) {
        return new SecretKeySpec(keyBytes, "AES");
    }
}