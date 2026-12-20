package com.red_escuela.backend.crm.collection.repository;

import com.red_escuela.backend.crm.collection.entity.PaymentPromise;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface PaymentPromiseRepository extends JpaRepository<PaymentPromise, Long> {

    Page<PaymentPromise> findByCollectionCaseIdOrderByRegisteredAtDescIdDesc(Long collectionCaseId, Pageable pageable);

    List<PaymentPromise> findByCollectionCaseIdInOrderByRegisteredAtDescIdDesc(Collection<Long> collectionCaseIds);

    List<PaymentPromise> findByContactNoteIdIn(Collection<Long> contactNoteIds);

    @Query("select promise.id from PaymentPromise promise where promise.settledAt is null and promise.promisedDate < :today order by promise.id")
    List<Long> findUnsettledIdsDueBefore(LocalDate today);
}
