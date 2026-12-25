package com.red_escuela.backend.evaluation.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.shared.domain.Grade;

@Getter
@Setter
@Entity
@Table(name = "exam_board_registration")
public class ExamBoardRegistration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version")
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_board_id", nullable = false)
    private ExamBoard examBoard;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_section_enrollment_id")
    private SubjectSectionEnrollment programSubjectSectionEnrollment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_section_enrollment_id")
    private CourseSubjectSectionEnrollment courseSubjectSectionEnrollment;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ExamBoardRegistrationStatus status;

    @Column(name = "registered_at", nullable = false)
    private LocalDateTime registeredAt;

    @Column(name = "manual_reason", length = 500)
    private String manualReason;

    @Column(name = "manual_actor_person_id")
    private Long manualActorPersonId;

    @Column(name = "written_score")
    private Grade writtenScore;

    @Column(name = "oral_score")
    private Grade oralScore;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "exam_board_registration_skipped_check", joinColumns = @JoinColumn(name = "registration_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "check_code", nullable = false)
    private Set<ExamBoardManualRegistrationCheck> manualSkippedChecks = new HashSet<>();

    public boolean isManual() {
        return manualReason != null;
    }

    public void recordManualRegistration(String reason, Long actorPersonId, Set<ExamBoardManualRegistrationCheck> skippedChecks) {
        manualReason = reason;
        manualActorPersonId = actorPersonId;
        manualSkippedChecks = new HashSet<>(skippedChecks);
    }

    public void clearPartialScores() {
        writtenScore = null;
        oralScore = null;
    }

    @PrePersist
    @PreUpdate
    private void validateSingleEnrollmentTarget() {
        boolean hasProgram = this.programSubjectSectionEnrollment != null;
        boolean hasCourse = this.courseSubjectSectionEnrollment != null;
        if (hasProgram == hasCourse) {
            throw new IllegalStateException(
                    "ExamBoardRegistration must reference exactly one enrollment: program OR course.");
        }
    }
}
