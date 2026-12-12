package com.red_escuela.backend.platform.specialist;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
public class InstituteCredentialHasher {

    public String hash(String rawCredential) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawCredential.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible en esta JVM", e);
        }
    }
}
