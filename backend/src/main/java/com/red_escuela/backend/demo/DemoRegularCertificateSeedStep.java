package com.red_escuela.backend.demo;

import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("demo")
public class DemoRegularCertificateSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 120;
    public static final int PENDING_REQUESTS = 3;
    public static final int VALID_CERTIFICATES = 2;
    public static final int REVOKED_CERTIFICATES = 1;

    private static final Logger log = LoggerFactory.getLogger(DemoRegularCertificateSeedStep.class);
    private static final String PROGRAM_KIND = "PROGRAM";
    private static final String STANDING_EVIDENCE = "Pagos al día verificados por Administración";
    private static final String REVOCATION_REASON = "Se emitió con un dato personal equivocado";

    private record Applicant(String username, long enrollmentId) {}

    private final DemoSeedSession session;
    private final CurrentBillingModePort billingMode;

    public DemoRegularCertificateSeedStep(DemoSeedSession session, CurrentBillingModePort billingMode) {
        this.session = session;
        this.billingMode = billingMode;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "constancias de alumno regular";
    }

    @Override
    public void seed(DemoDataset dataset) {
        if (billingMode.currentMode() == BillingMode.FULL) {
            log.info("Seed demo: con facturación completa el portal emite en el acto, no quedan pedidos pendientes; no se siembran constancias");
            return;
        }
        if (!session.api().get(DemoPersona.ADMIN, "/regular-certificates").isEmpty()) {
            return;
        }
        int needed = PENDING_REQUESTS + VALID_CERTIFICATES + REVOKED_CERTIFICATES;
        List<Applicant> applicants = regularApplicants(dataset, needed);
        List<Applicant> toIssue = applicants.subList(0, VALID_CERTIFICATES + REVOKED_CERTIFICATES);
        List<Applicant> toLeavePending = applicants.subList(toIssue.size(), needed);
        List<String> certificateIds = new ArrayList<>();
        for (Applicant applicant : toIssue) {
            submitRequest(applicant);
            certificateIds.add(issueCertificate(applicant));
        }
        String revokedCertificateId = certificateIds.get(0);
        session.api().post(DemoPersona.DIRECTOR, "/regular-certificates/" + revokedCertificateId + "/revoke", Map.of("reason", REVOCATION_REASON));
        toLeavePending.forEach(this::submitRequest);
    }

    private List<Applicant> regularApplicants(DemoDataset dataset, int needed) {
        List<Applicant> applicants = new ArrayList<>();
        for (int index = 0; index < dataset.studentCount() && applicants.size() < needed; index++) {
            String username = DemoPeopleSeedStep.studentUsername(index);
            Long studentId = DemoPeopleSeedStep.findStudentId(session, username);
            enrolledProgramEnrollmentIds(studentId).stream()
                    .filter(this::isInstitutionallyRegular)
                    .findFirst()
                    .ifPresent(enrollmentId -> applicants.add(new Applicant(username, enrollmentId)));
        }
        if (applicants.size() < needed) {
            throw new IllegalStateException("Solo " + applicants.size() + " alumnos demo son regulares y hacen falta " + needed);
        }
        return applicants;
    }

    private List<Long> enrolledProgramEnrollmentIds(Long studentId) {
        List<Long> enrollmentIds = new ArrayList<>();
        for (JsonNode enrollment : session.api().get(DemoPersona.ADMIN, "/students/" + studentId + "/program-enrollments")) {
            if ("ENROLLED".equals(enrollment.path("status").asString(""))) {
                enrollmentIds.add(enrollment.get("id").asLong());
            }
        }
        return enrollmentIds;
    }

    private boolean isInstitutionallyRegular(long enrollmentId) {
        JsonNode regularity = session.api().get(DemoPersona.ADMIN,
                "/regular-certificates/eligibility?kind=" + PROGRAM_KIND + "&enrollmentId=" + enrollmentId);
        return regularity.path("institutionallyRegular").asBoolean(false);
    }

    private void submitRequest(Applicant applicant) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("kind", PROGRAM_KIND);
        request.put("enrollmentId", applicant.enrollmentId());
        session.api().post(applicant.username(), "/me/regular-certificates", request);
    }

    private String issueCertificate(Applicant applicant) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("kind", PROGRAM_KIND);
        request.put("enrollmentId", applicant.enrollmentId());
        request.put("standingConfirmed", true);
        request.put("standingEvidence", STANDING_EVIDENCE);
        return session.api().post(DemoPersona.ADMIN, "/regular-certificates", request).get("id").asString();
    }
}
