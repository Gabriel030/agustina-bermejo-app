package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.OfferingPriceStatusResponse;
import com.red_escuela.backend.academicstructure.dto.UnsettledPriceResponse;
import com.red_escuela.backend.academicstructure.domain.CourseNotFoundException;
import com.red_escuela.backend.academicstructure.domain.ProgramNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.shared.pricing.OfferingFee;
import com.red_escuela.backend.shared.pricing.OfferingPriceApprovalReader;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetOfferingPriceStatusService implements GetOfferingPriceStatusUseCase {

    private final OfferingPriceApprovalReader approvalReader;
    private final CourseRepository courseRepository;
    private final ProgramRepository programRepository;

    public GetOfferingPriceStatusService(OfferingPriceApprovalReader approvalReader, CourseRepository courseRepository,
                                         ProgramRepository programRepository) {
        this.approvalReader = approvalReader;
        this.courseRepository = courseRepository;
        this.programRepository = programRepository;
    }

    @Override
    public boolean requiresApproval() {
        return approvalReader.requiresApproval();
    }

    @Override
    public OfferingPriceStatusResponse ofCourse(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new CourseNotFoundException(courseId);
        }
        OfferingReference course = OfferingReference.ofCourse(courseId);
        return new OfferingPriceStatusResponse(approvalReader.requiresApproval(),
                unsettled(course, OfferingFee.MONTHLY_INSTALLMENT), null);
    }

    @Override
    public OfferingPriceStatusResponse ofProgram(Long programId) {
        if (!programRepository.existsById(programId)) {
            throw new ProgramNotFoundException(programId);
        }
        OfferingReference program = OfferingReference.ofProgram(programId);
        return new OfferingPriceStatusResponse(approvalReader.requiresApproval(),
                unsettled(program, OfferingFee.MONTHLY_INSTALLMENT), unsettled(program, OfferingFee.ENROLLMENT_FEE));
    }

    private UnsettledPriceResponse unsettled(OfferingReference offering, OfferingFee fee) {
        return approvalReader.findUnsettledPrice(offering, fee).map(UnsettledPriceResponse::from).orElse(null);
    }
}
