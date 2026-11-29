package com.school.party.domain.community.security;

import com.school.party.domain.user.repository.LocalCredentialRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

/**
 * A digest of the stored password hash. The login session keeps the digest taken at login; when the
 * password is reset the stored hash changes, so every session opened with the old password stops
 * matching and is rejected. The session never holds the hash itself.
 */
@Component
public class CredentialFingerprint {
    public static final String SESSION_ATTRIBUTE = CredentialFingerprint.class.getName() + ".atLogin";
    private final LocalCredentialRepository credentials;
    public CredentialFingerprint(LocalCredentialRepository credentials) { this.credentials = credentials; }

    /** The current fingerprint, or null when the user has no local password. */
    public String of(long userId) {
        return credentials.findByUserId(userId).map(c -> digest(c.getPasswordHash())).orElse(null);
    }

    private static String digest(String passwordHash) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(passwordHash.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
