package com.red_escuela.backend.testsupport;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.platform.panel.enabled=true",
        "app.platform.panel-client.enabled=true",
        "app.platform.panel-client.credential=ic_end-to-end-credential",
        "app.platform.panel-client.tick=PT1H",
        "app.platform.panel-client.initial-delay=PT1H",
        "app.feedback.upload-tick=PT1H",
        "app.rate-limit.feedback-ingest.capacity=2"})
public abstract class AbstractPanelEndToEndIT extends AbstractIntegrationTest {

    protected static final String CREDENTIAL = "ic_end-to-end-credential";
    private static final int PORT = freePort();

    @DynamicPropertySource
    static void panelOverItself(DynamicPropertyRegistry registry) {
        registry.add("server.port", () -> PORT);
        registry.add("app.platform.panel-client.url", () -> "http://127.0.0.1:" + PORT);
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
