package com.red_escuela.backend.identity.passkey;

import com.red_escuela.backend.identity.specialist.PasskeyUserAgentSummarizer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasskeyUserAgentSummarizerTest {

    private final PasskeyUserAgentSummarizer summarizer = new PasskeyUserAgentSummarizer();

    @Test
    void chromeOnAndroidIsSummarizedWithoutTheFullUserAgent() {
        String userAgent = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36";

        assertThat(summarizer.summarize(userAgent)).contains("Chrome · Android");
    }

    @Test
    void edgeIsNotReportedAsChrome() {
        String userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36 Edg/126.0.0.0";

        assertThat(summarizer.summarize(userAgent)).contains("Edge · Windows");
    }

    @Test
    void safariOnIphoneIsReportedAsIos() {
        String userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1";

        assertThat(summarizer.summarize(userAgent)).contains("Safari · iOS");
    }

    @Test
    void blankOrUnknownUserAgentHasNoSummary() {
        assertThat(summarizer.summarize(null)).isEmpty();
        assertThat(summarizer.summarize("  ")).isEmpty();
        assertThat(summarizer.summarize("curl/8.0")).isEmpty();
    }
}
