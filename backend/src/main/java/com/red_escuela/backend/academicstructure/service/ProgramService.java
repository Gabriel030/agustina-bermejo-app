package com.red_escuela.backend.academicstructure.service;
import com.red_escuela.backend.academicstructure.api.CurrentCurriculumPlanProvider;
import com.red_escuela.backend.academicstructure.api.PricedOfferingFinder;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;

import com.red_escuela.backend.academicstructure.domain.CreditsUsage;
import com.red_escuela.backend.shared.exception.RequestFieldRequiredException;
import com.red_escuela.backend.academicstructure.dto.CreateProgramRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateProgramRequest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.academicstructure.domain.CatalogArea;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramLevel;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.academicstructure.exception.OfferingListPriceNotPositiveException;
import com.red_escuela.backend.academicstructure.domain.ProgramNotFoundException;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
import com.red_escuela.backend.academicstructure.exception.ProgramHasEnrolledStudentsException;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.data.domain.Sort;
import org.springframework.util.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.CurrencyMismatchException;
import com.red_escuela.backend.shared.domain.Money;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import com.red_escuela.backend.shared.pricing.OfferingFee;
import com.red_escuela.backend.shared.pricing.OfferingPriceCatalog;
import com.red_escuela.backend.shared.pricing.OfferingReference;

@Service
public class ProgramService {

    private final ProgramRepository programRepository;
    private final OfferingPriceCatalog offeringPriceCatalog;
    private final OfferingListPriceReader listPriceReader;
    private final CurrentPersonService currentPersonService;
    private final CurrentCurriculumPlanProvider currentPlanProvider;
    private final CurriculumPlanEditPolicy editPolicy;
    private final CurriculumPlanEnrollmentActivityPort enrollmentActivityPort;
    private final AuditTrail auditTrail;
    private final PricedOfferingFinder pricedOfferingFinder;

    public ProgramService(ProgramRepository programRepository, OfferingPriceCatalog offeringPriceCatalog, OfferingListPriceReader listPriceReader,
                          CurrentPersonService currentPersonService, CurrentCurriculumPlanProvider currentPlanProvider,
                          CurriculumPlanEditPolicy editPolicy, CurriculumPlanEnrollmentActivityPort enrollmentActivityPort,
                          AuditTrail auditTrail, PricedOfferingFinder pricedOfferingFinder) {
        this.pricedOfferingFinder = pricedOfferingFinder;
        this.programRepository = programRepository;
        this.offeringPriceCatalog = offeringPriceCatalog;
        this.listPriceReader = listPriceReader;
        this.currentPersonService = currentPersonService;
        this.currentPlanProvider = currentPlanProvider;
        this.editPolicy = editPolicy;
        this.enrollmentActivityPort = enrollmentActivityPort;
        this.auditTrail = auditTrail;
    }

    @Transactional
    public Program create(CreateProgramRequest request) {
        requirePositive(request.price(), "la cuota");
        requirePositive(request.enrollmentFeeAmount(), "la matrícula");
        Currency currency = resolveCurrency(request.price(), request.enrollmentFeeAmount(), request.currency());
        boolean usesCredits = request.usesCreditsOrDefault();
        requireCreditsWhenUsed(usesCredits, request.totalCreditsRequired());
        Program program = Program.builder()
                .name(request.name())
                .totalYears(request.totalYears())
                .usesCredits(usesCredits)
                .totalCreditsRequired(CreditsUsage.creditsOf(usesCredits, request.totalCreditsRequired(), "totalCreditsRequired"))
                .totalHoursRequired(request.totalHoursRequired())
                .teachingMode(request.teachingMode())
                .level(request.level())
                .graduationProfile(request.graduationProfile())
                .admissionRequirements(request.admissionRequirements())
                .awardedTitle(request.awardedTitle() == null || request.awardedTitle().isBlank() ? null : request.awardedTitle().trim())
                .status(StatusType.ACTIVE)
                .currency(currency)
                .catalogArea(request.area())
                .build();
        program = programRepository.save(program);
        currentPlanProvider.createInitialPlanOf(program);
        registerInitialOfferingPrices(program, request.price(), request.enrollmentFeeAmount(), request.priceEffectiveFrom());
        return withListPrices(program);
    }

    @Transactional
    public Program update(Long id, UpdateProgramRequest request) {
        Program program = findOrThrow(id);
        requirePositiveWhenPresent(request.getPrice(), "la cuota");
        requirePositiveWhenPresent(request.getEnrollmentFeeAmount(), "la matrícula");
        Person actor = currentPersonService.resolveCurrentPerson();
        Optional.ofNullable(request.getName()).ifPresent(program::setName);
        boolean changesTotals = request.getTotalYears() != null || request.getTotalCreditsRequired() != null
                || request.getUsesCredits() != null
                || request.getTotalHoursRequired() != null;
        CurriculumPlan currentPlan = changesTotals ? currentPlanProvider.currentPlanOfAdoptingItsTotals(program) : null;
        if (currentPlan != null) {
            currentPlan = editPolicy.lockEditableStructureOf(currentPlan.getId());
        }
        Optional.ofNullable(request.getTotalYears()).ifPresent(program::setTotalYears);
        adjustIfChanged(program, OfferingFee.MONTHLY_INSTALLMENT, request.getPrice(), request.getPriceEffectiveFrom(), actor, listPriceReader.findProgramTuition(program.getId()));
        adjustIfChanged(program, OfferingFee.ENROLLMENT_FEE, request.getEnrollmentFeeAmount(), request.getPriceEffectiveFrom(), actor, listPriceReader.findProgramEnrollmentFee(program.getId()));
        changeCreditsUsage(program, request);
        applyClearable(request.getTotalHoursRequired(), program::setTotalHoursRequired);
        if (currentPlan != null) {
            currentPlan.mirrorTotalsOf(program);
        }
        applyClearable(request.getTeachingMode(), program::setTeachingMode);
        applyClearable(request.getLevel(), program::setLevel);
        applyClearable(blankAsEmpty(request.getGraduationProfile()), program::setGraduationProfile);
        applyClearable(blankAsEmpty(request.getAdmissionRequirements()), program::setAdmissionRequirements);
        applyClearable(blankAsEmpty(request.getAwardedTitle()), program::setAwardedTitle);
        Optional.ofNullable(request.getArea()).ifPresent(program::assignCatalogArea);
        return withListPrices(programRepository.save(program));
    }

    private static void changeCreditsUsage(Program program, UpdateProgramRequest request) {
        Optional.ofNullable(request.getUsesCredits()).ifPresent(program::setUsesCredits);
        boolean creditsChanged = request.getTotalCreditsRequired() != null || !program.isUsesCredits();
        if (creditsChanged) {
            program.setTotalCreditsRequired(CreditsUsage.creditsOf(program.isUsesCredits(),
                    request.getTotalCreditsRequired(), "totalCreditsRequired"));
        }
    }

    private static void requireCreditsWhenUsed(boolean usesCredits, Integer totalCreditsRequired) {
        if (usesCredits && totalCreditsRequired == null) {
            throw new RequestFieldRequiredException("totalCreditsRequired es obligatorio cuando la carrera usa créditos");
        }
    }

    private static <T> void applyClearable(Optional<T> requested, Consumer<T> setter) {
        if (requested != null) {
            setter.accept(requested.orElse(null));
        }
    }

    private static Optional<String> blankAsEmpty(Optional<String> requested) {
        return requested == null ? null : requested.map(String::trim).filter(text -> !text.isEmpty());
    }

    public List<Program> list(StatusType status, Boolean visibleInCatalog) {
        return list(status, visibleInCatalog, null, null);
    }

    public List<Program> list(StatusType status, Boolean visibleInCatalog, CatalogArea area) {
        return list(status, visibleInCatalog, area, null);
    }

    public List<Program> list(StatusType status, Boolean visibleInCatalog, CatalogArea area, ProgramLevel level) {
        List<Program> matching = programRepository.findAll(Sort.by("name", "id")).stream()
                .filter(program -> status == null || program.getStatus() == status)
                .filter(program -> visibleInCatalog == null || program.isVisibleInCatalog() == visibleInCatalog)
                .filter(program -> area == null || program.getCatalogArea() == area)
                .filter(program -> level == null || program.getLevel() == level)
                .toList();
        List<Program> programs = Boolean.TRUE.equals(visibleInCatalog) ? onlyPriced(matching) : matching;
        List<Long> ids = programs.stream().map(Program::getId).toList();
        Map<Long, Money> tuitions = listPriceReader.findProgramTuitions(ids);
        Map<Long, Money> enrollmentFees = listPriceReader.findProgramEnrollmentFees(ids);
        programs.forEach(program -> program.showListPrices(tuitions.get(program.getId()), enrollmentFees.get(program.getId())));
        return programs;
    }

    private List<Program> onlyPriced(List<Program> programs) {
        Set<Long> priced = pricedOfferingFinder.findPricedProgramIds(programs.stream().map(Program::getId).toList());
        return programs.stream().filter(program -> priced.contains(program.getId())).toList();
    }

    public Program get(Long id) {
        return withListPrices(findOrThrow(id));
    }

    private Program withListPrices(Program program) {
        program.showListPrices(listPriceReader.findProgramTuition(program.getId()).orElse(null),
                listPriceReader.findProgramEnrollmentFee(program.getId()).orElse(null));
        return program;
    }

    private static void requirePositive(Money price, String concept) {
        if (price == null || price.amount().signum() <= 0) {
            throw new OfferingListPriceNotPositiveException(concept);
        }
    }

    private static void requirePositiveWhenPresent(Money price, String concept) {
        if (price != null) {
            requirePositive(price, concept);
        }
    }

    @Transactional
    public void deactivate(Long id, String reason) {
        Program program = findOrThrow(id);
        int studentCount = enrollmentActivityPort.countEnrolledStudentsInProgram(id);
        boolean hasStudents = studentCount > 0;
        boolean hasReason = StringUtils.hasText(reason);
        if (hasStudents && !hasReason) {
            throw new ProgramHasEnrolledStudentsException(id, studentCount);
        }
        program.setStatus(StatusType.INACTIVE);
        programRepository.save(program);
        if (hasStudents) {
            auditTrail.record(new AuditRecord(AuditAction.PROGRAM_DEACTIVATED_WITH_STUDENTS, AuditEntityType.PROGRAM, id,
                    StatusType.ACTIVE.name(), StatusType.INACTIVE.name(), reason));
        }
    }

    @Transactional
    public void reactivate(Long id) {
        Program program = findOrThrow(id);
        program.setStatus(StatusType.ACTIVE);
        programRepository.save(program);
    }

    private void adjustIfChanged(Program program, OfferingFee fee, Money requested, LocalDate requestedStart, Person actor, Optional<Money> current) {
        if (requested == null) {
            return;
        }
        program.requireProgramCurrency(requested);
        if (current.filter(price -> price.amount().compareTo(requested.amount()) == 0).isPresent()) {
            return;
        }
        offeringPriceCatalog.adjustOfferingPrice(OfferingReference.ofProgram(program.getId()), fee, requested, requestedStart, actor.getId());
    }

    private void registerInitialOfferingPrices(Program program, Money tuitionRequested, Money enrollmentFeeRequested, LocalDate requestedStart) {
        Person actor = currentPersonService.resolveCurrentPerson();
        offeringPriceCatalog.registerInitialOfferingPrice(OfferingReference.ofProgram(program.getId()), OfferingFee.MONTHLY_INSTALLMENT, tuitionRequested, requestedStart, actor.getId());
        offeringPriceCatalog.registerInitialOfferingPrice(OfferingReference.ofProgram(program.getId()), OfferingFee.ENROLLMENT_FEE, enrollmentFeeRequested, requestedStart, actor.getId());
    }

    private static Currency resolveCurrency(Money price, Money enrollmentFee, Currency requested) {
        Currency currency = Optional.ofNullable(price).map(Money::currency)
                .or(() -> Optional.ofNullable(enrollmentFee).map(Money::currency))
                .or(() -> Optional.ofNullable(requested))
                .orElse(Currency.ARS);
        if (requested != null && requested != currency) {
            throw new CurrencyMismatchException(requested, currency);
        }
        if (enrollmentFee != null && enrollmentFee.currency() != currency) {
            throw new CurrencyMismatchException(currency, enrollmentFee.currency());
        }
        return currency;
    }

    private Program findOrThrow(Long id) {
        return programRepository.findById(id).orElseThrow(() -> new ProgramNotFoundException(id));
    }
}
