package com.red_escuela.backend.evaluation.repository;

import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChange;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChangeStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamBoardGradeChangeRepository extends JpaRepository<ExamBoardGradeChange, Long> {

    List<ExamBoardGradeChange> findByExamBoardIdOrderByChangedAtAscIdAsc(Long examBoardId);

    List<ExamBoardGradeChange> findByExamBoardIdAndStatus(Long examBoardId, ExamBoardGradeChangeStatus status);

    Optional<ExamBoardGradeChange> findByIdAndExamBoardId(Long id, Long examBoardId);

    boolean existsByExamBoardIdAndStatus(Long examBoardId, ExamBoardGradeChangeStatus status);

    boolean existsByRegistrationIdAndFieldAndStatus(Long registrationId, ExamBoardGradeField field, ExamBoardGradeChangeStatus status);
}
