package com.red_escuela.backend.platform.api;

import com.red_escuela.backend.platform.infrastructure.PanelHeartbeatClient;
import com.red_escuela.backend.platform.model.PanelUploadReply;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PanelBinaryUploader {

    private final PanelHeartbeatClient panelClient;

    public PanelBinaryUploader(PanelHeartbeatClient panelClient) {
        this.panelClient = panelClient;
    }

    public PanelUploadReply putBinary(String path, String contentType, Map<String, String> extraHeaders, byte[] content) {
        return panelClient.putBinary(path, contentType, extraHeaders, content);
    }
}
