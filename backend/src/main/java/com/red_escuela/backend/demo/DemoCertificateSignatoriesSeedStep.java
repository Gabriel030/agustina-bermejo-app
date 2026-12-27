package com.red_escuela.backend.demo;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@Profile("demo")
public class DemoCertificateSignatoriesSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 120;

    static final String PRINCIPAL_NAME = "María Elena Garay";
    static final String SECRETARY_NAME = "Rubén Aguilar";
    static final String INACTIVE_NAME = "Silvia Roldán";

    private static final String SIGNATORIES_PATH = "/certificate-signatories";
    private static final List<String> ALL_DOCUMENT_TYPES = List.of("GRADUATION_APPROVAL", "REGULAR_STUDENT_CERTIFICATE",
            "APPROVED_SUBJECTS_CERTIFICATE", "EXAM_REGISTRATION_CERTIFICATE", "EXAM_CERTIFICATE", "REPORT");
    private static final List<String> PROOF_DOCUMENT_TYPES = List.of("REGULAR_STUDENT_CERTIFICATE", "EXAM_REGISTRATION_CERTIFICATE");

    private final DemoSeedSession session;

    public DemoCertificateSignatoriesSeedStep(DemoSeedSession session) {
        this.session = session;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "firmantes de certificados";
    }

    @Override
    public void seed(DemoDataset dataset) {
        List<JsonNode> remaining = new ArrayList<>();
        session.api().get(DemoPersona.DIRECTOR, SIGNATORIES_PATH + "?size=100").path("content").forEach(remaining::add);
        long principalId = claim(remaining, PRINCIPAL_NAME);
        long secretaryId = claim(remaining, SECRETARY_NAME);
        long inactiveId = claim(remaining, INACTIVE_NAME);
        save(principalId, PRINCIPAL_NAME, "Directora", ALL_DOCUMENT_TYPES);
        save(secretaryId, SECRETARY_NAME, "Secretario Académico", ALL_DOCUMENT_TYPES);
        save(inactiveId, INACTIVE_NAME, "Regente", PROOF_DOCUMENT_TYPES);
        setActive(principalId, true);
        setActive(secretaryId, true);
        setActive(inactiveId, false);
    }

    private long claim(List<JsonNode> remaining, String name) {
        Optional<JsonNode> byName = remaining.stream().filter(node -> name.equals(node.path("name").asString(""))).findFirst();
        Optional<JsonNode> picked = byName.isPresent() || INACTIVE_NAME.equals(name) ? byName : remaining.stream().findFirst();
        picked.ifPresent(remaining::remove);
        return picked.map(node -> node.get("id").asLong()).orElseGet(() -> create(name));
    }

    private long create(String name) {
        return session.api().post(DemoPersona.DIRECTOR, SIGNATORIES_PATH, body(name, "Directora", ALL_DOCUMENT_TYPES)).get("id").asLong();
    }

    private void save(long id, String name, String role, List<String> documentTypes) {
        session.api().put(DemoPersona.DIRECTOR, SIGNATORIES_PATH + "/" + id, body(name, role, documentTypes));
    }

    private void setActive(long id, boolean active) {
        session.api().post(DemoPersona.DIRECTOR, SIGNATORIES_PATH + "/" + id + (active ? "/activate" : "/deactivate"), null);
    }

    private Map<String, Object> body(String name, String role, List<String> documentTypes) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("role", role);
        body.put("allowedDocumentTypes", documentTypes);
        return body;
    }
}
