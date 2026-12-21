package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.enrollment.dto.ProspectApplicationResponse;
import com.red_escuela.backend.enrollment.dto.ProspectSummaryResponse;
import com.red_escuela.backend.enrollment.dto.StartProspectApplicationRequest;
import com.red_escuela.backend.enrollment.usecase.prospect.GetProspectSummaryUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.StartProspectApplicationCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.StartProspectApplicationUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiresModule(RequiresModule.CRM)
@RestController
@RequestMapping("/prospects")
public class ProspectFunnelController {

    private final StartProspectApplicationUseCase startProspectApplication;
    private final GetProspectSummaryUseCase getProspectSummary;

    public ProspectFunnelController(StartProspectApplicationUseCase startProspectApplication,
                                    GetProspectSummaryUseCase getProspectSummary) {
        this.startProspectApplication = startProspectApplication;
        this.getProspectSummary = getProspectSummary;
    }

    @PostMapping("/{id}/applications")
    @RequiresPermission(code = "enrollment.manage_prospects")
    public ProspectApplicationResponse startApplication(@PathVariable Long id,
                                                        @Valid @RequestBody StartProspectApplicationRequest request) {
        return startProspectApplication.start(new StartProspectApplicationCommand(id, request));
    }

    @GetMapping("/summary")
    @RequiresPermission(code = "enrollment.read_prospects")
    public ProspectSummaryResponse summary() {
        return getProspectSummary.getProspectSummary();
    }
}
