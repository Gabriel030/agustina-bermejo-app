package com.red_escuela.backend.crm.campaign.entity;

import com.red_escuela.backend.crm.campaign.domain.CampaignChannel;
import com.red_escuela.backend.crm.campaign.domain.CampaignKind;
import com.red_escuela.backend.crm.campaign.domain.CampaignStatus;
import com.red_escuela.backend.crm.campaign.domain.CampaignTerms;
import com.red_escuela.backend.crm.campaign.exception.CampaignEndedException;
import com.red_escuela.backend.crm.campaign.exception.CampaignNotActiveException;
import com.red_escuela.backend.crm.campaign.exception.CampaignNotDraftException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "campaign")
@Getter
@NoArgsConstructor
public class Campaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "discount_definition_id", nullable = false)
    private Long discountDefinitionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 30)
    private CampaignKind kind;

    @Column(name = "program_id", nullable = false)
    private Long programId;

    @Column(name = "program_cohort_id")
    private Long programCohortId;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_to", nullable = false)
    private LocalDate validTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CampaignStatus status;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "campaign_channel", joinColumns = @JoinColumn(name = "campaign_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 30)
    private Set<CampaignChannel> channels = new HashSet<>();

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_by_person_id", nullable = false)
    private Long createdByPersonId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static Campaign draft(CampaignTerms terms, CampaignKind kind, Long createdByPersonId, LocalDateTime now) {
        Campaign campaign = new Campaign();
        campaign.status = CampaignStatus.DRAFT;
        campaign.createdByPersonId = createdByPersonId;
        campaign.createdAt = now;
        campaign.apply(terms, kind, now);
        return campaign;
    }

    public void edit(CampaignTerms terms, CampaignKind kind, LocalDateTime now) {
        if (status != CampaignStatus.DRAFT) {
            throw new CampaignNotDraftException();
        }
        apply(terms, kind, now);
    }

    public boolean activate(LocalDateTime now) {
        if (status == CampaignStatus.ACTIVE) {
            return false;
        }
        if (status == CampaignStatus.ENDED) {
            throw new CampaignEndedException();
        }
        status = CampaignStatus.ACTIVE;
        updatedAt = now;
        return true;
    }

    public boolean end(LocalDateTime now) {
        if (status == CampaignStatus.ENDED) {
            return false;
        }
        if (status == CampaignStatus.DRAFT) {
            throw new CampaignNotActiveException();
        }
        status = CampaignStatus.ENDED;
        updatedAt = now;
        return true;
    }

    public boolean expiredOn(LocalDate today) {
        return status == CampaignStatus.ACTIVE && validTo.isBefore(today);
    }

    public boolean isActive() {
        return status == CampaignStatus.ACTIVE;
    }

    public boolean isActiveOn(LocalDate date) {
        return isActive() && !date.isBefore(validFrom) && !date.isAfter(validTo);
    }

    public boolean coversEnrollment(Long enrolledProgramId, Long enrolledCohortId, LocalDate approvedOn) {
        boolean sameProgram = programId.equals(enrolledProgramId);
        boolean sameCohort = programCohortId == null || programCohortId.equals(enrolledCohortId);
        boolean withinValidity = !approvedOn.isBefore(validFrom) && !approvedOn.isAfter(validTo);
        return isActive() && sameProgram && sameCohort && withinValidity;
    }

    public boolean hasVersion(long expected) {
        return version == expected;
    }

    public String auditSnapshot() {
        return "status=" + status + ", definition=" + discountDefinitionId + ", program=" + programId + ", cohort=" + programCohortId
                + ", " + validFrom + "/" + validTo;
    }

    private void apply(CampaignTerms terms, CampaignKind newKind, LocalDateTime now) {
        this.name = terms.name();
        this.discountDefinitionId = terms.discountDefinitionId();
        this.kind = newKind;
        this.programId = terms.programId();
        this.programCohortId = terms.programCohortId();
        this.validFrom = terms.validFrom();
        this.validTo = terms.validTo();
        this.channels.clear();
        this.channels.addAll(terms.channels());
        this.updatedAt = now;
    }
}
