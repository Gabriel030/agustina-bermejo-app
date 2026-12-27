package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.exception.FeedbackDisabledException;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.feedback")
@Getter
@Setter
public class FeedbackSettings {
    private boolean enabled = false;
    private int dailyLimit = 20;
    private int pendingPerPersonLimit = 20;
    private int pendingGlobalLimit = 500;

    public void requireEnabled() {
        if (!enabled) {
            throw new FeedbackDisabledException();
        }
    }
}
