package com.caesar.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Component
public class AuthTokenService {
    private static final long TOKEN_TTL_MILLIS = 12L * 60 * 60 * 1000;
    private final byte[] secret;

    public AuthTokenService(@Value("${caesar.auth.secret:change-this-caesar-signing-secret-before-production}") String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String issue(String username) {
        long expiresAt = System.currentTimeMillis() + TOKEN_TTL_MILLIS;
        String payload = username + "." + expiresAt;
        String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return encoded + "." + sign(encoded);
    }

    public String verify(String token) {
        if (token == null) return null;
        int separator = token.indexOf('.');
        if (separator <= 0 || separator != token.lastIndexOf('.')) return null;
        String encoded = token.substring(0, separator);
        if (!constantTimeEquals(sign(encoded), token.substring(separator + 1))) return null;
        try {
            String payload = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
            int split = payload.lastIndexOf('.');
            if (split <= 0) return null;
            String username = payload.substring(0, split);
            long expiresAt = Long.parseLong(payload.substring(split + 1));
            return expiresAt > System.currentTimeMillis() ? username : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Could not sign authentication token", e);
        }
    }

    private boolean constantTimeEquals(String left, String right) {
        if (left == null || right == null) return false;
        return java.security.MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }
}
