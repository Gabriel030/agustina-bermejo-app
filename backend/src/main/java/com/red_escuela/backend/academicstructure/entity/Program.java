package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.ProgramDuration;
import java.util.Objects;
import com.red_escuela.backend.academicstructure.domain.AttendanceRegime;
import com.red_escuela.backend.academicstructure.domain.CatalogArea;
import org.springframework.modulith.NamedInterface;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.CurrencyMismatchException;
import com.red_escuela.backend.shared.domain.Money;
import java.time.LocalDateTime;
import java.util.List;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.academicstructure.exception.CurricularYearOutOfRangeException;

@NamedInterface("model")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "program")
public class Program {
    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name")
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private StatusType status;

    @Transient
    private Money listPrice;

    @Transient
    private Money listEnrollmentFee;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false)
    private Currency currency = Currency.ARS;

    @Column(name = "total_years")
    private Integer totalYears;

    @Column(name = "total_months")
    private Integer totalMonths;

    @Builder.Default
    @Column(name = "total_credits_required", nullable = false)
    private Integer totalCreditsRequired = 0;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "attendance_regime", nullable = false)
    private AttendanceRegime attendanceRegime = AttendanceRegime.PER_CLASS;

    @Column(name = "class_hour_minutes")
    private Integer classHourMinutes;

    @Column(name = "total_hours_required")
    private Integer totalHoursRequired;

    @Column(name = "visible_in_catalog", nullable = false)
    private boolean visibleInCatalog = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "catalog_area")
    private CatalogArea catalogArea;

    @Column(name = "catalog_published_at")
    private LocalDateTime catalogPublishedAt;

    public void changeCatalogVisibility(boolean visible, CatalogArea requestedArea, LocalDateTime now) {
        this.visibleInCatalog = visible;
        if (requestedArea != null) {
            this.catalogArea = requestedArea;
        }
        if (visible && catalogPublishedAt == null) {
            this.catalogPublishedAt = now;
        }
    }

    @Column(name = "image_path", length = 500)
    private String imagePath;

    @Enumerated(EnumType.STRING)
    @Column(name = "teaching_mode")
    private TeachingMode teachingMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "level")
    private ProgramLevel level;

    @Column(name = "graduation_profile", columnDefinition = "TEXT")
    private String graduationProfile;

    @Column(name = "admission_requirements", columnDefinition = "TEXT")
    private String admissionRequirements;

    @OneToMany(mappedBy = "program", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProgramSubject> programSubjectsList;

    public void requireCurricularYearWithinDuration(Integer curricularYear) {
        if (curricularYear == null) {
            return;
        }
        if (curricularYear < 1 || (totalYears != null && curricularYear > totalYears)) {
            throw new CurricularYearOutOfRangeException(curricularYear, totalYears);
        }
    }

    @Column(name = "awarded_title", length = 200)
    private String awardedTitle;

    public Money priceAsMoney() {
        return listPrice;
    }

    public Money enrollmentFeeAsMoney() {
        return listEnrollmentFee;
    }

    public void showListPrices(Money tuition, Money enrollmentFee) {
        listPrice = tuition;
        listEnrollmentFee = enrollmentFee;
    }

    public void changeAttendanceRegime(AttendanceRegime regime, Integer minutes) {
        attendanceRegime = regime;
        classHourMinutes = minutes;
    }

    public void requireProgramCurrency(Money money) {
        if (money.currency() != currency) {
            throw new CurrencyMismatchException(currency, money.currency());
        }
    }

    @Version
    @Column(name = "version")
    private Long version;

    @Builder.Default
    @Column(name = "uses_credits", nullable = false)
    private boolean usesCredits = true;

    public boolean hasCurriculumTotalsOf(CurriculumPlan plan) {
        return Objects.equals(totalYears, plan.getTotalYears())
                && usesCredits == plan.isUsesCredits()
                && Objects.equals(totalCreditsRequired, plan.getTotalCreditsRequired())
                && Objects.equals(totalHoursRequired, plan.getTotalHoursRequired());
    }

    public void adoptCurriculumTotals(CurriculumPlan plan) {
        this.totalYears = plan.getTotalYears();
        this.totalMonths = plan.getTotalMonths();
        this.usesCredits = plan.isUsesCredits();
        this.totalCreditsRequired = plan.getTotalCreditsRequired();
        this.totalHoursRequired = plan.getTotalHoursRequired();
    }

    public void assignCatalogArea(CatalogArea area) {
        this.catalogArea = area;
    }

    public Integer durationInMonths() {
        return ProgramDuration.monthsFor(totalYears, totalMonths);
    }

    @PrePersist
    @PreUpdate
    void alignDurationWithYears() {
        totalMonths = durationInMonths();
    }

}
