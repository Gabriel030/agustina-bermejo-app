package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.CatalogArea;
import org.springframework.modulith.NamedInterface;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Optional;
import java.time.LocalDateTime;
import java.time.YearMonth;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.CurrencyMismatchException;
import com.red_escuela.backend.shared.domain.Money;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.academicstructure.exception.InvalidRegistrationWindowException;

@NamedInterface("model")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "course")
public class Course {
    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name")
    private String name;

    @OneToMany(mappedBy = "course", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CourseSubject> courseSubjectList;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "term_id", nullable = false)
    private Term term;

    @Column(name = "schedule")
    private String schedule;

    @Column(name = "capacity")
    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private StatusType isActive;

    @Column(name = "registration_start")
    private LocalDateTime registrationStart;

    @Column(name = "registration_end")
    private LocalDateTime registrationEnd;

    @Transient
    private Money listPrice;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false)
    private Currency currency = Currency.ARS;

    @Column(name = "duration_months")
    private Integer durationMonths;

    @Column(name = "waitlist_deadline_offset_days")
    private Integer waitlistDeadlineOffsetDays;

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

    public Money priceAsMoney() {
        return listPrice;
    }

    public void showListPrice(Money tuition) {
        listPrice = tuition;
    }

    public void requireCourseCurrency(Money money) {
        if (money.currency() != currency) {
            throw new CurrencyMismatchException(currency, money.currency());
        }
    }

    public void requireValidRegistrationWindow() {
        if (registrationStart != null && registrationEnd != null && registrationEnd.isBefore(registrationStart)) {
            throw new InvalidRegistrationWindowException(registrationStart, registrationEnd);
        }
    }

    public boolean isRegistrationOpenAt(LocalDateTime moment) {
        return (registrationStart == null || !moment.isBefore(registrationStart))
                && (registrationEnd == null || !moment.isAfter(registrationEnd));
    }

    public boolean hasCapacityFor(long occupiedCount) {
        return capacity == null || occupiedCount < capacity;
    }

    public boolean canGenerateInvoice(YearMonth period, long invoicesGeneratedInWindow) {
        return term.contains(period) && (durationMonths == null || invoicesGeneratedInWindow < durationMonths);
    }

    public Integer remainingInvoices(long invoicesGeneratedInWindow) {
        return durationMonths == null ? null : durationMonths - (int) invoicesGeneratedInWindow;
    }

    public Optional<LocalDate> waitlistDeadlineFor(LocalDate editionStart) {
        return Optional.ofNullable(waitlistDeadlineOffsetDays).map(editionStart::plusDays);
    }

    public boolean waitlistDeadlineHasPassed(LocalDate editionStart, LocalDate editionEnd, LocalDate today) {
        return waitlistDeadlineFor(editionStart).or(() -> Optional.ofNullable(editionEnd))
                .map(today::isAfter)
                .orElse(false);
    }

    @Column(name = "duration_hours")
    private Integer durationHours;

    @Column(name = "awarded_title", length = 200)
    private String awardedTitle;

    @Column(name = "audience_and_outcomes", columnDefinition = "TEXT")
    private String audienceAndOutcomes;

    @Column(name = "admission_requirements", columnDefinition = "TEXT")
    private String admissionRequirements;

    public void assignCatalogArea(CatalogArea area) {
        this.catalogArea = area;
    }
}
