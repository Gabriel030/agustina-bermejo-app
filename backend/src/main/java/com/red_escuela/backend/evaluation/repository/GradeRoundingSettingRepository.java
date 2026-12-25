package com.red_escuela.backend.evaluation.repository;

import com.red_escuela.backend.evaluation.entity.GradeRoundingSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GradeRoundingSettingRepository extends JpaRepository<GradeRoundingSetting, Long> {

    Optional<GradeRoundingSetting> findFirstBySubjectIdAndEffectiveFromYearLessThanEqualOrderByEffectiveFromYearDesc(
            Long subjectId, int year);

    Optional<GradeRoundingSetting> findFirstBySubjectIdIsNullAndEffectiveFromYearLessThanEqualOrderByEffectiveFromYearDesc(
            int year);

    Optional<GradeRoundingSetting> findBySubjectIdAndEffectiveFromYear(Long subjectId, int effectiveFromYear);

    Optional<GradeRoundingSetting> findBySubjectIdIsNullAndEffectiveFromYear(int effectiveFromYear);

    List<GradeRoundingSetting> findBySubjectIdOrderByEffectiveFromYear(Long subjectId);

    List<GradeRoundingSetting> findBySubjectIdIsNullOrderByEffectiveFromYear();
}
