package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Service
public class ExamBoardRegisteredCounter {

    private final ExamBoardRegistrationRepository registrationRepository;

    public ExamBoardRegisteredCounter(ExamBoardRegistrationRepository registrationRepository) {
        this.registrationRepository = registrationRepository;
    }

    @Transactional(readOnly = true)
    public Map<Long, Integer> countByExamBoardIds(Collection<Long> examBoardIds) {
        Map<Long, Integer> counts = new HashMap<>();
        if (examBoardIds.isEmpty()) {
            return counts;
        }
        for (Object[] row : registrationRepository.countActiveByExamBoardIds(examBoardIds)) {
            counts.put((Long) row[0], ((Long) row[1]).intValue());
        }
        return counts;
    }
}
