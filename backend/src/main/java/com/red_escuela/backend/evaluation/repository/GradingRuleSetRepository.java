package com.red_escuela.backend.evaluation.repository;

import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GradingRuleSetRepository extends JpaRepository<GradingRuleSetEntity, Long> {

    List<GradingRuleSetEntity> findAllByOrderByUpdatedAtDescIdDesc();

    List<GradingRuleSetEntity> findAllByFamilyOrderByUpdatedAtDescIdDesc(GradingRuleFamily family);
}
