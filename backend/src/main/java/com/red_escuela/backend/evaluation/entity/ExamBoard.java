package com.red_escuela.backend.evaluation.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotYetTakenException;

@Getter
@Setter
@Entity
@Table(name = "exam_board")
public class ExamBoard {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version")
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_subject_id")
    private CourseSubject courseSubject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "term_id", nullable = false)
    private Term term;

    @Column(name = "exam_date", nullable = false)
    private LocalDateTime examDate;

    @Column(name = "classroom")
    private String classroom;

    @Column(name = "registration_start")
    private LocalDateTime registrationStart;

    @Column(name = "registration_end")
    private LocalDateTime registrationEnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ExamBoardStatus status;

    @Column(name = "capacity")
    private Integer capacity;

    @Column(name = "canceled_at")
    private LocalDateTime canceledAt;

    @Column(name = "cancel_reason")
    private String cancelReason;

    @Column(name = "rescheduled_from")
    private LocalDateTime rescheduledFrom;

    @Column(name = "book_number", length = 40)
    private String bookNumber;

    @Column(name = "folio_number", length = 40)
    private String folioNumber;

    @OneToMany(mappedBy = "examBoard", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ExamBoardInstructor> tribunal;

    public void close(LocalDateTime now) {
        if (status == ExamBoardStatus.CLOSED) {
            return;
        }
        if (now.isBefore(examDate)) {
            throw new ExamBoardNotYetTakenException(id);
        }
        status = ExamBoardStatus.CLOSED;
    }

    public void recordBookAndFolio(String newBookNumber, String newFolioNumber) {
        bookNumber = newBookNumber;
        folioNumber = newFolioNumber;
    }

    public void reopen() {
        status = ExamBoardStatus.SCHEDULED;
    }

    public void reschedule(LocalDateTime newExamDate, LocalDateTime newRegistrationStart, LocalDateTime newRegistrationEnd, String newClassroom) {
        rescheduledFrom = examDate;
        examDate = newExamDate;
        registrationStart = newRegistrationStart;
        registrationEnd = newRegistrationEnd;
        classroom = newClassroom;
    }

    public void cancel(LocalDateTime now, String reason) {
        status = ExamBoardStatus.CANCELED;
        canceledAt = now;
        cancelReason = reason;
    }

    @PrePersist
    @PreUpdate
    private void validateSingleTarget() {
        boolean hasSubject = this.subject != null;
        boolean hasCourseSubject = this.courseSubject != null;
        if (hasSubject == hasCourseSubject) {
            throw new IllegalStateException("ExamBoard must reference exactly one target: subject OR courseSubject.");
        }
    }
}
