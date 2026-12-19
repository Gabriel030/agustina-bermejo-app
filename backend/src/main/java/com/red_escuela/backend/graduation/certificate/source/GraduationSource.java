package com.red_escuela.backend.graduation.certificate.source;

import com.red_escuela.backend.graduation.certificate.engine.CertificateSnapshot;
import com.red_escuela.backend.graduation.certificate.entity.GraduationCertificateKind;

import java.util.Optional;

public interface GraduationSource {

    GraduationCertificateKind kind();

    void requireEligible(Long enrollmentId);

    default void lockForIssuance(Long enrollmentId) {
    }

    default Optional<String> importedRegistryNumberOf(Long enrollmentId) {
        return Optional.empty();
    }

    CertificateSnapshot snapshotOf(Long enrollmentId);

    Long studentIdOf(Long enrollmentId);

    Long titleIdOf(Long enrollmentId);
}
