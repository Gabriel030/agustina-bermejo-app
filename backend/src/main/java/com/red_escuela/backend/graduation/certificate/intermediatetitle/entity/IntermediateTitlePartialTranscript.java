package com.red_escuela.backend.graduation.certificate.intermediatetitle.entity;

import com.red_escuela.backend.graduation.certificate.engine.CertificateCode;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.PartialTranscriptSnapshot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "intermediate_title_partial_transcript")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntermediateTitlePartialTranscript {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(name = "code", nullable = false, length = 26, updatable = false)
    private String code;

    @Column(name = "certificate_id", nullable = false, updatable = false)
    private Long certificateId;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private LocalDateTime issuedAt;

    @Column(name = "issued_by_id", nullable = false, updatable = false)
    private Long issuedById;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "snapshot", nullable = false, columnDefinition = "jsonb", updatable = false)
    private PartialTranscriptSnapshot snapshot;

    @Column(name = "template_ref", nullable = false, length = 40, updatable = false)
    private String templateRef;

    @Column(name = "render_engine_version", nullable = false, length = 20, updatable = false)
    private String renderEngineVersion;

    @Column(name = "pdf_sha256", nullable = false, length = 64, updatable = false)
    private String pdfSha256;

    public static IntermediateTitlePartialTranscript create(Long certificateId, CertificateCode code, PartialTranscriptSnapshot snapshot,
                                                            String pdfSha256, String renderEngineVersion, LocalDateTime issuedAt,
                                                            Long issuedById) {
        return IntermediateTitlePartialTranscript.builder()
                .code(code.value())
                .certificateId(certificateId)
                .issuedAt(issuedAt)
                .issuedById(issuedById)
                .snapshot(snapshot)
                .templateRef(snapshot.templateRef())
                .renderEngineVersion(renderEngineVersion)
                .pdfSha256(pdfSha256)
                .build();
    }

    public CertificateCode transcriptCode() {
        return new CertificateCode(code);
    }
}
