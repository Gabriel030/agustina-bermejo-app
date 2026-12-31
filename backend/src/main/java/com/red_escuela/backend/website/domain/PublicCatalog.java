package com.red_escuela.backend.website.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

public record PublicCatalog(int schemaVersion, Instant generatedAt, CatalogSite site, List<CatalogOffering> offerings) {

    public String contentFingerprint() {
        String content = schemaVersion + "|" + site + "|" + offerings;
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
