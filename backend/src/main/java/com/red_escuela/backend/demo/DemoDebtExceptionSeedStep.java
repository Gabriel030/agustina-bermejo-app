package com.red_escuela.backend.demo;

import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@Profile("demo")
public class DemoDebtExceptionSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 170;

    static final String UNUSED_EXCEPTION_REASON = "Plan de pagos acordado con Dirección, regulariza la cuota atrasada este mes";
    static final String USED_EXCEPTION_REASON = "Necesita la constancia para presentarla en su trabajo, abona la deuda el viernes";

    private static final String DOCUMENT_TYPE = "REGULAR_STUDENT_CERTIFICATE";
    private static final String EXCEPTIONS_PATH = "/document-debt-exceptions";
    private static final int VALIDITY_DAYS = 7;

    private final DemoSeedSession session;
    private final CurrentBillingModePort billingMode;

    public DemoDebtExceptionSeedStep(DemoSeedSession session, CurrentBillingModePort billingMode) {
        this.session = session;
        this.billingMode = billingMode;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "excepciones por deuda";
    }

    @Override
    public void seed(DemoDataset dataset) {
        boolean studentsWithDebtExist = DemoDataset.FULL.equals(dataset.name()) && billingMode.currentMode() == BillingMode.FULL;
        if (!studentsWithDebtExist || alreadySeeded()) {
            return;
        }
        DemoBillingCatalog.StudentSpec unusedStudent = DemoBillingCatalog.student(DemoBillingCatalog.Scenario.OVERDUE_BLOCKED);
        DemoBillingCatalog.StudentSpec usedStudent = DemoBillingCatalog.student(DemoBillingCatalog.Scenario.OVERDUE_ENABLED_BY_EXCEPTION);
        issueException(unusedStudent, UNUSED_EXCEPTION_REASON);
        long usedExceptionId = issueException(usedStudent, USED_EXCEPTION_REASON);
        session.api().download(DemoPersona.ADMIN, EXCEPTIONS_PATH + "/" + usedExceptionId + "/pdf");
    }

    private boolean alreadySeeded() {
        return session.api().get(DemoPersona.ADMIN, EXCEPTIONS_PATH).path("content").size() > 0;
    }

    private long issueException(DemoBillingCatalog.StudentSpec student, String reason) {
        long studentId = DemoPeopleSeedStep.findStudentId(session, student.username());
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("studentId", studentId);
        request.put("documentType", DOCUMENT_TYPE);
        request.put("enrollmentId", enrolledProgramEnrollmentId(studentId));
        request.put("reason", reason);
        request.put("validityDays", VALIDITY_DAYS);
        return session.api().post(DemoPersona.ADMIN, EXCEPTIONS_PATH, request).get("id").asLong();
    }

    private long enrolledProgramEnrollmentId(long studentId) {
        for (JsonNode enrollment : session.api().get(DemoPersona.ADMIN, "/students/" + studentId + "/program-enrollments")) {
            if ("ENROLLED".equals(enrollment.path("status").asString(""))) {
                return enrollment.get("id").asLong();
            }
        }
        throw new IllegalStateException("El alumno demo " + studentId + " no tiene una inscripción a carrera vigente");
    }
}
