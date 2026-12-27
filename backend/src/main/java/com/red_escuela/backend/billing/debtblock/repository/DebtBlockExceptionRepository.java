package com.red_escuela.backend.billing.debtblock.repository;

import com.red_escuela.backend.billing.debtblock.domain.DebtBlockException;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DebtBlockExceptionRepository extends JpaRepository<DebtBlockException, Long> {

    boolean existsByStudentIdAndContextAndRevokedAtIsNullAndExpiredAtIsNull(Long studentId, DebtBlockContext context);

    @Query("""
            select count(e) > 0 from DebtBlockException e
            where e.studentId = :studentId and e.context = :context and e.revokedAt is null and e.expiredAt is null
              and e.expiresAt > :moment and (:termId is null or e.termId = :termId)
            """)
    boolean existsInEffect(@Param("studentId") Long studentId, @Param("context") DebtBlockContext context, @Param("termId") Long termId,
                           @Param("moment") LocalDateTime moment);

    @Query("""
            select max(e.expiresAt) from DebtBlockException e
            where e.studentId = :studentId and e.context = :context and e.revokedAt is null and e.expiredAt is null
              and e.expiresAt > :moment and (:termId is null or e.termId = :termId)
            """)
    Optional<LocalDateTime> findLatestExpiryInEffect(@Param("studentId") Long studentId, @Param("context") DebtBlockContext context, @Param("termId") Long termId,
                                                     @Param("moment") LocalDateTime moment);

    @Query("""
            select distinct e.studentId from DebtBlockException e
            where e.studentId in :studentIds and e.context = :context and e.revokedAt is null and e.expiredAt is null and e.expiresAt > :moment
            """)
    List<Long> findStudentIdsWithExceptionInEffect(@Param("studentIds") Collection<Long> studentIds, @Param("context") DebtBlockContext context,
                                                   @Param("moment") LocalDateTime moment);

    @Query("select e from DebtBlockException e where e.revokedAt is null and e.expiredAt is null and e.expiresAt <= :moment")
    List<DebtBlockException> findDueToExpire(@Param("moment") LocalDateTime moment);

    @Query("select e from DebtBlockException e where e.studentId = :studentId and e.revokedAt is null and e.expiredAt is null and e.expiresAt <= :moment")
    List<DebtBlockException> findDueToExpireOfStudent(@Param("studentId") Long studentId, @Param("moment") LocalDateTime moment);

    List<DebtBlockException> findByStudentIdOrderByGrantedAtDescIdDesc(Long studentId);

    List<DebtBlockException> findByStudentIdAndContextAndTermIdOrderByGrantedAtDescIdDesc(Long studentId, DebtBlockContext context, Long termId);
}
