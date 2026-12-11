package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.billing.invoice.service.InvoiceView;
import com.red_escuela.backend.billing.invoice.service.InvoiceViewLoader;
import java.time.Clock;
import com.red_escuela.backend.billing.dto.DebtorSummaryResponse;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class DebtorListingReader {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceViewLoader invoiceViewLoader;
    private final Clock clock;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final ProgramEnrollmentRepository programEnrollmentRepository;

    public DebtorListingReader(InvoiceRepository invoiceRepository, InvoiceViewLoader invoiceViewLoader, Clock clock,
                               CourseEnrollmentRepository courseEnrollmentRepository, ProgramEnrollmentRepository programEnrollmentRepository) {
        this.invoiceRepository = invoiceRepository;
        this.invoiceViewLoader = invoiceViewLoader;
        this.clock = clock;
        this.courseEnrollmentRepository = courseEnrollmentRepository;
        this.programEnrollmentRepository = programEnrollmentRepository;
    }

    @Transactional(readOnly = true)
    public List<DebtorSummaryResponse> listDebtors(String sortBy) {
        Map<String, DebtorAccumulator> accumulators = new LinkedHashMap<>();
        for (InvoiceView view : invoiceViewLoader.loadInvoiceViews(invoiceRepository.findByPaymentStatusWithLines(InvoicePaymentStatus.OVERDUE))) {
            Invoice invoice = view.invoice();
            if (view.courseEnrollment() != null) {
                CourseEnrollment enrollment = courseEnrollmentRepository.findById(view.courseEnrollment().enrollmentId()).orElseThrow();
                Student student = enrollment.getStudent();
                accumulators.computeIfAbsent(student.getId() + "/" + invoice.currency(), key -> new DebtorAccumulator(student, invoice.currency()))
                        .add(enrollment.getCourse().getName(), invoice);
            } else if (view.programEnrollment() != null) {
                ProgramEnrollment enrollment = programEnrollmentRepository.findById(view.programEnrollment().enrollmentId()).orElseThrow();
                Student student = enrollment.getStudent();
                accumulators.computeIfAbsent(student.getId() + "/" + invoice.currency(), key -> new DebtorAccumulator(student, invoice.currency()))
                        .add(enrollment.getProgram().getName(), invoice);
            }
        }
        Comparator<DebtorSummaryResponse> comparator = "DEBT_AMOUNT".equals(sortBy)
                ? Comparator.<DebtorSummaryResponse, Currency>comparing(row -> row.totalDebt().currency())
                .thenComparing(row -> row.totalDebt().amount(), Comparator.reverseOrder())
                : Comparator.comparing(DebtorSummaryResponse::debtAgeDays, Comparator.reverseOrder());

        return accumulators.values().stream()
                .map(accumulator -> accumulator.toResponse(LocalDate.now(clock)))
                .sorted(comparator)
                .collect(Collectors.toList());
    }

    private static class DebtorAccumulator {
        private final Student student;
        private String primaryEnrollmentName;
        private LocalDate oldestDueDate;
        private Money totalDebt;

        DebtorAccumulator(Student student, Currency currency) {
            this.student = student;
            this.totalDebt = Money.zero(currency);
        }

        void add(String enrollmentName, Invoice invoice) {
            Money remaining = invoice.getAmounts().outstandingAmount().value();
            totalDebt = totalDebt.plus(remaining.isNegative() ? Money.zero(remaining.currency()) : remaining);
            if (oldestDueDate == null || invoice.getDueDate().isBefore(oldestDueDate)) {
                oldestDueDate = invoice.getDueDate();
                primaryEnrollmentName = enrollmentName;
            }
        }

        DebtorSummaryResponse toResponse(LocalDate today) {
            Person person = student.getPerson();
            int debtAgeDays = oldestDueDate != null
                    ? (int) ChronoUnit.DAYS.between(oldestDueDate, today)
                    : 0;
            return new DebtorSummaryResponse(
                    student.getId(),
                    person.getName() + " " + person.getLastname(),
                    person.getDni(),
                    primaryEnrollmentName,
                    totalDebt,
                    debtAgeDays
            );
        }
    }
}
