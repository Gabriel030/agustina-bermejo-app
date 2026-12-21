package com.red_escuela.backend.identity.specialist;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;

@Component
public class PasskeyUserAgentSummarizer {
    private static final int MAX_LENGTH = 120;

    public Optional<String> summarize(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return Optional.empty();
        }
        String normalized = userAgent.toLowerCase(Locale.ROOT);
        String browser = browserOf(normalized);
        String system = systemOf(normalized);
        if (browser == null && system == null) {
            return Optional.empty();
        }
        String summary = browser == null ? system : system == null ? browser : browser + " · " + system;
        return Optional.of(summary.length() > MAX_LENGTH ? summary.substring(0, MAX_LENGTH) : summary);
    }

    private static String browserOf(String userAgent) {
        if (userAgent.contains("edg/") || userAgent.contains("edga/") || userAgent.contains("edgios/")) {
            return "Edge";
        }
        if (userAgent.contains("opr/") || userAgent.contains("opera")) {
            return "Opera";
        }
        if (userAgent.contains("firefox/") || userAgent.contains("fxios/")) {
            return "Firefox";
        }
        if (userAgent.contains("chrome/") || userAgent.contains("crios/")) {
            return "Chrome";
        }
        if (userAgent.contains("safari/")) {
            return "Safari";
        }
        return null;
    }

    private static String systemOf(String userAgent) {
        if (userAgent.contains("android")) {
            return "Android";
        }
        if (userAgent.contains("iphone") || userAgent.contains("ipad") || userAgent.contains("ipod")) {
            return "iOS";
        }
        if (userAgent.contains("windows")) {
            return "Windows";
        }
        if (userAgent.contains("mac os x") || userAgent.contains("macintosh")) {
            return "macOS";
        }
        if (userAgent.contains("cros")) {
            return "ChromeOS";
        }
        if (userAgent.contains("linux")) {
            return "Linux";
        }
        return null;
    }
}
