package com.afrotherapy.admin;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.config.AfroTherapyProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AdminSessionService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AfroTherapyProperties properties;
    private final ConcurrentHashMap<String, Instant> sessions = new ConcurrentHashMap<>();

    public AdminSessionService(AfroTherapyProperties properties) {
        this.properties = properties;
    }

    public String login(String password) {
        String expected = properties.admin().password();
        if (!StringUtils.hasText(expected)) {
            throw new ApiException(503, "Set ADMIN_PASSWORD before opening the desk.");
        }
        if (password == null || !constantTimeEquals(expected, password)) {
            throw new ApiException(401, "That password is not right.");
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        sessions.put(token, Instant.now().plusSeconds(12 * 60 * 60));
        return token;
    }

    public boolean valid(String token) {
        if (!StringUtils.hasText(token)) {
            return false;
        }
        Instant expiry = sessions.get(token);
        if (expiry == null) {
            return false;
        }
        if (expiry.isBefore(Instant.now())) {
            sessions.remove(token);
            return false;
        }
        return true;
    }

    private boolean constantTimeEquals(String left, String right) {
        return MessageDigest.isEqual(
                left.getBytes(StandardCharsets.UTF_8),
                right.getBytes(StandardCharsets.UTF_8)
        );
    }
}
