package com.zaobian.order.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.zaobian.order.common.ApiException;

import org.springframework.http.HttpStatus;

@Service
public class AdminTokenService {

    private final byte[] secret;
    private final long ttlSeconds;

    public AdminTokenService(
            @Value("${app.admin.token-secret}") String secret,
            @Value("${app.admin.token-ttl-seconds:28800}") long ttlSeconds
    ) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = ttlSeconds;
    }

    public AdminSession create(String username, String displayName) {
        long expiresAt = Instant.now().plusSeconds(ttlSeconds).toEpochMilli();
        String payload = username + "|" + expiresAt;
        String encoded = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return new AdminSession(
                encoded + "." + sign(encoded),
                username,
                displayName,
                Instant.ofEpochMilli(expiresAt)
        );
    }

    public String requireUsername(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw unauthorized();
        }

        String token = authorization.substring(7).trim();
        int split = token.lastIndexOf('.');
        if (split <= 0) {
            throw unauthorized();
        }

        String encoded = token.substring(0, split);
        String signature = token.substring(split + 1);
        if (!MessageDigest.isEqual(
                signature.getBytes(StandardCharsets.UTF_8),
                sign(encoded).getBytes(StandardCharsets.UTF_8))) {
            throw unauthorized();
        }

        try {
            String payload = new String(
                    Base64.getUrlDecoder().decode(encoded),
                    StandardCharsets.UTF_8
            );
            String[] parts = payload.split("\\|");
            if (parts.length != 2 || Instant.now().toEpochMilli() > Long.parseLong(parts[1])) {
                throw unauthorized();
            }
            return parts[0];
        } catch (IllegalArgumentException exception) {
            throw unauthorized();
        }
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to sign admin token", exception);
        }
    }

    private ApiException unauthorized() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "ADMIN_UNAUTHORIZED", "管理员登录已失效，请重新登录");
    }
}
