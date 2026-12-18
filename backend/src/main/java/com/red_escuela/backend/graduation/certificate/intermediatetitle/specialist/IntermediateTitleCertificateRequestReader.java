package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequestStatus;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRequestRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class IntermediateTitleCertificateRequestReader {

    static final int MAX_LISTED = 200;

    private final IntermediateTitleCertificateRequestRepository repository;
    private final IntermediateTitleCertificateResponses responses;
    private final CurrentActorFinder currentActorFinder;

    public IntermediateTitleCertificateRequestReader(IntermediateTitleCertificateRequestRepository repository,
                                                     IntermediateTitleCertificateResponses responses,
                                                     CurrentActorFinder currentActorFinder) {
        this.repository = repository;
        this.responses = responses;
        this.currentActorFinder = currentActorFinder;
    }

    public List<IntermediateTitleCertificateRequestResponse> list(IntermediateTitleCertificateRequestStatus status) {
        return repository.findByOptionalStatus(status, PageRequest.of(0, MAX_LISTED)).stream().map(responses::of).toList();
    }

    public List<IntermediateTitleCertificateRequestResponse> listOwn() {
        return repository.findByStudentIdOrderByRequestedAtDescIdDesc(currentActorFinder.currentStudentId()).stream()
                .map(responses::of).toList();
    }
}
