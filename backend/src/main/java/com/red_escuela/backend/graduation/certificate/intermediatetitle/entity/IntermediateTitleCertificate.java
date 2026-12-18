package com.red_escuela.backend.graduation.certificate.intermediatetitle.entity;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.IntermediateTitleCertificateSnapshot;
import com.red_escuela.backend.graduation.certificate.engine.CertificateCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "intermediate_title_certificate")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntermediateTitleCertificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(name = "code", nullable = false, length = 26, updatable = false)
    private String code;

    @Column(name = "request_id", nullable = false, updatable = false)
    private Long requestId;

    @Column(name = "program_enrollment_id", nullable = false, updatable = false)
    private Long programEnrollmentId;

    @Column(name = "student_id", nullable = false, updatable = false)
    private Long studentId;

    @Column(name = "intermediate_title_id", nullable = false, updatable = false)
    private Long intermediateTitleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private IntermediateTitleCertificateStatus status;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private LocalDateTime issuedAt;

    @Column(name = "issued_by_id", nullable = false, updatable = false)
    private Long issuedById;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "snapshot", nullable = false, columnDefinition = "jsonb", updatable = false)
    private IntermediateTitleCertificateSnapshot snapshot;

    @Column(name = "template_ref", nullable = false, length = 40, updatable = false)
    private String templateRef;

    @Column(name = "render_engine_version", nullable = false, length = 20, updatable = false)
    private String renderEngineVersion;

    @Column(name = "registry_number", length = 20)
    private String registryNumber;

    @Column(name = "pdf_sha256", nullable = false, length = 64, updatable = false)
    private String pdfSha256;

    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    @Column(name = "revoked_by_id")
    private Long revokedById;

    @Column(name = "revocation_reason", length = 500)
    private String revocationReason;

    public static IntermediateTitleCertificate createValid(IntermediateTitleCertificateRequest request, CertificateCode code,
                                                           IntermediateTitleCertificateSnapshot snapshot, String pdfSha256,
                                                           String renderEngineVersion, LocalDateTime issuedAt, Long issuedById) {
        return IntermediateTitleCertificate.builder()
                .code(code.value())
                .requestId(request.getId())
                .programEnrollmentId(request.getProgramEnrollmentId())
                .studentId(request.getStudentId())
                .intermediateTitleId(request.getIntermediateTitleId())
                .status(IntermediateTitleCertificateStatus.VALID)
                .issuedAt(issuedAt)
                .issuedById(issuedById)
                .snapshot(snapshot)
                .templateRef(snapshot.templateRef())
                .renderEngineVersion(renderEngineVersion)
                .pdfSha256(pdfSha256)
                .build();
    }

    public boolean isRevocable() {
        return status == IntermediateTitleCertificateStatus.VALID;
    }

    public void revoke(String reason, Long revokedById, LocalDateTime revokedAt) {
        this.status = IntermediateTitleCertificateStatus.REVOKED;
        this.revocationReason = reason;
        this.revokedById = revokedById;
        this.revokedAt = revokedAt;
    }

    public CertificateCode certificateCode() {
        return new CertificateCode(code);
    }
}
