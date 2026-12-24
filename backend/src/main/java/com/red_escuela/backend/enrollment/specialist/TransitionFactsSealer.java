package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.enrollment.policy.TransitionFactsSnapshot;
import com.red_escuela.backend.enrollment.policy.TransitionStudentFacts;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class TransitionFactsSealer {

    private final ObjectMapper objectMapper;

    public TransitionFactsSealer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public SealedTransitionFacts seal(TransitionStudentFacts facts) {
        String json = objectMapper.writeValueAsString(TransitionFactsSnapshot.of(facts));
        return new SealedTransitionFacts(json, sha256Of(json));
    }

    public TransitionFactsSnapshot open(String snapshotJson) {
        return objectMapper.readValue(snapshotJson, TransitionFactsSnapshot.class);
    }

    private static String sha256Of(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no disponible", exception);
        }
    }
}
