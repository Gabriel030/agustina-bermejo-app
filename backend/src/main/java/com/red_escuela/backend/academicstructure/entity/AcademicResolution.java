package com.red_escuela.backend.academicstructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "academic_resolution")
public class AcademicResolution {
    public static final String PENDING_ISSUER = "SIN DATOS";
    private static final int SNAPSHOT_MAX_LENGTH = 100;

    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "number", nullable = false)
    private String number;

    @Column(name = "issuer", nullable = false)
    private String issuer;

    @Column(name = "issued_on", nullable = false)
    private LocalDate issuedOn;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "data_pending", nullable = false)
    private boolean dataPending;

    @Column(name = "notes")
    private String notes;

    @Column(name = "transition_clause")
    private String transitionClause;

    @Column(name = "supersedes_resolution_id")
    private Long supersedesResolutionId;

    @Column(name = "rectifies_resolution_id")
    private Long rectifiesResolutionId;

    public static AcademicResolution register(String number, String issuer, LocalDate issuedOn, LocalDate effectiveFrom,
                                              String notes, String transitionClause, Long supersedesResolutionId,
                                              Long rectifiesResolutionId) {
        AcademicResolution resolution = new AcademicResolution();
        resolution.revise(number, issuer, issuedOn, effectiveFrom, notes, transitionClause, supersedesResolutionId,
                rectifiesResolutionId);
        return resolution;
    }

    public static AcademicResolution pendingFor(Long programId, int versionNumber, LocalDate validFrom) {
        AcademicResolution resolution = new AcademicResolution();
        resolution.number = "SIN-DATOS-" + programId + "-v" + versionNumber;
        resolution.issuer = PENDING_ISSUER;
        resolution.issuedOn = validFrom;
        resolution.effectiveFrom = validFrom;
        resolution.dataPending = true;
        return resolution;
    }

    public void revise(String number, String issuer, LocalDate issuedOn, LocalDate effectiveFrom, String notes,
                       String transitionClause, Long supersedesResolutionId, Long rectifiesResolutionId) {
        this.number = number;
        this.issuer = issuer;
        this.issuedOn = issuedOn;
        this.effectiveFrom = effectiveFrom;
        this.notes = notes;
        this.transitionClause = transitionClause;
        this.supersedesResolutionId = supersedesResolutionId;
        this.rectifiesResolutionId = rectifiesResolutionId;
        this.dataPending = false;
    }

    public String snapshot() {
        String compact = issuedOn + "|" + effectiveFrom + "|" + (dataPending ? "pendiente" : "cargada") + "|" + issuer + "|" + number;
        return compact.length() <= SNAPSHOT_MAX_LENGTH ? compact : compact.substring(0, SNAPSHOT_MAX_LENGTH);
    }
}
