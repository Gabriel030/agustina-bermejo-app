package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.billing.discount.domain.LabeledStudentDiscount;
import com.red_escuela.backend.billing.discount.repository.StudentDiscountRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class CurrentStudentDiscountReader {
    private final StudentDiscountRepository repository;
    private final LabeledStudentDiscountReader labeledReader;
    private final CurrentActorFinder currentActorFinder;

    public CurrentStudentDiscountReader(StudentDiscountRepository repository, LabeledStudentDiscountReader labeledReader, CurrentActorFinder currentActorFinder) {
        this.repository = repository;
        this.labeledReader = labeledReader;
        this.currentActorFinder = currentActorFinder;
    }

    @Transactional(readOnly = true)
    public List<LabeledStudentDiscount> readDiscountsOfCurrentStudent() {
        return labeledReader.readLabeled(repository.findByStudentIdOrderByIdDesc(currentActorFinder.currentStudentId()), false);
    }
}
