package com.red_escuela.backend.crm.offer.repository;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferStatus;
import com.red_escuela.backend.crm.offer.entity.DiscountOffer;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DiscountOfferRepository extends JpaRepository<DiscountOffer, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from DiscountOffer o where o.id = :id")
    Optional<DiscountOffer> findLockedById(@Param("id") Long id);

    boolean existsByStudentIdAndCategoryAndStatusIn(Long studentId, DiscountBudgetCategory category, Collection<DiscountOfferStatus> statuses);

    @Query("select o.id from DiscountOffer o where o.status = :status and o.expiresAt <= :now order by o.id")
    List<Long> findDueIds(@Param("status") DiscountOfferStatus status, @Param("now") LocalDateTime now);

    @Query("select o.id from DiscountOffer o where o.studentId = :studentId and o.status in :statuses order by o.id")
    List<Long> findIdsByStudentAndStatuses(@Param("studentId") Long studentId, @Param("statuses") Collection<DiscountOfferStatus> statuses);
}
