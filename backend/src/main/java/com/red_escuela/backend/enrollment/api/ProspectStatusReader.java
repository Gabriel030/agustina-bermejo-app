package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class ProspectStatusReader {

    private final ProspectFollowUpRepository followUpRepository;

    public ProspectStatusReader(ProspectFollowUpRepository followUpRepository) {
        this.followUpRepository = followUpRepository;
    }

    public boolean isLost(Long studentId) {
        return followUpRepository.findById(studentId).map(followUp -> followUp.isIn(ProspectStage.LOST)).orElse(false);
    }
}
