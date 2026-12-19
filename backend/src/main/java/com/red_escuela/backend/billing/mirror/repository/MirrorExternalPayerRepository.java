package com.red_escuela.backend.billing.mirror.repository;

import com.red_escuela.backend.billing.mirror.domain.MirrorExternalPayer;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MirrorExternalPayerRepository extends JpaRepository<MirrorExternalPayer, Long> {

    @Query("""
            select count(p) > 0 from MirrorExternalPayer p
            where p.studentId = :studentId and p.endedAt is null
              and ((:programEnrollmentId is null and p.programEnrollmentId is null) or p.programEnrollmentId = :programEnrollmentId)
            """)
    boolean existsActive(@Param("studentId") Long studentId, @Param("programEnrollmentId") Long programEnrollmentId);

    boolean existsByStudentIdAndEndedAtIsNull(Long studentId);

    List<MirrorExternalPayer> findByStudentIdOrderByMarkedAtDescIdDesc(Long studentId);
}
