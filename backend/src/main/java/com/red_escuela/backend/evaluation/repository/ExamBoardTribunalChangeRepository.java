package com.red_escuela.backend.evaluation.repository;

import com.red_escuela.backend.evaluation.entity.ExamBoardTribunalChange;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamBoardTribunalChangeRepository extends JpaRepository<ExamBoardTribunalChange, Long> {

    List<ExamBoardTribunalChange> findByExamBoardIdOrderByOccurredAtAscIdAsc(Long examBoardId);
}
