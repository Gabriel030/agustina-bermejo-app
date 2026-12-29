package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.enrollment.exception.PlanTransitionApplyDisabledException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PlanTransitionApplySettings {

    @Value("${app.plan-transition.apply-enabled:false}")
    private boolean applyEnabled;

    public void requireApplyEnabled() {
        if (!applyEnabled) {
            throw new PlanTransitionApplyDisabledException();
        }
    }
}
