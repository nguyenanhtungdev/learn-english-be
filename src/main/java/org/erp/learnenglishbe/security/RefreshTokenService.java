package org.erp.learnenglishbe.security;

import org.erp.learnenglishbe.entity.RefreshToken;
import org.erp.learnenglishbe.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository repo;
    private final SecureRandom random = new SecureRandom();

    @Value("${jwt.refresh-expiration}")
    private long refreshExpirationMillis;

    @Value("${jwt.refresh-pepper}")
    private String pepper;

    public RefreshTokenService(RefreshTokenRepository repo) {
        this.repo = repo;
    }

    /** tạo refresh token dạng random string (base64url) */
    public String newPlainToken() {
        byte[] bytes = new byte[48]; // 48 bytes ~ 64 chars base64url
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** hash refresh token để lưu DB */
    public String hash(String plainToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest((plainToken + pepper).getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hashed); // 64 hex chars
        } catch (Exception e) {
            throw new IllegalStateException("Cannot hash token", e);
        }
    }

    public RefreshToken saveNew(UUID accountId, String plainToken) {
        String tokenHash = hash(plainToken);
        RefreshToken rt = new RefreshToken();
        rt.setTokenHash(tokenHash);
        rt.setAccountId(accountId);
        rt.setExpiresAt(Instant.now().plusMillis(refreshExpirationMillis));
        return repo.save(rt);
    }

    public RefreshToken requireValid(String plainToken) {
        String tokenHash = hash(plainToken);
        RefreshToken rt = repo.findByTokenHash(tokenHash)
                .orElseThrow(() -> new RuntimeException("REFRESH_TOKEN_NOT_FOUND"));

        if (rt.isRevoked()) throw new RuntimeException("REFRESH_TOKEN_REVOKED");
        if (rt.isExpired()) throw new RuntimeException("REFRESH_TOKEN_EXPIRED");

        return rt;
    }

    /** rotate: revoke token cũ + tạo token mới */
    public String rotate(RefreshToken oldToken) {
        String newPlain = newPlainToken();
        String newHash = hash(newPlain);

        oldToken.setRevokedAt(Instant.now());
        oldToken.setReplacedByTokenHash(newHash);
        repo.save(oldToken);

        RefreshToken next = new RefreshToken();
        next.setTokenHash(newHash);
        next.setAccountId(oldToken.getAccountId());
        next.setExpiresAt(Instant.now().plusMillis(refreshExpirationMillis));
        repo.save(next);

        return newPlain;
    }

    public void revoke(String plainToken) {
        String tokenHash = hash(plainToken);
        repo.findByTokenHash(tokenHash).ifPresent(rt -> {
            rt.setRevokedAt(Instant.now());
            repo.save(rt);
        });
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
