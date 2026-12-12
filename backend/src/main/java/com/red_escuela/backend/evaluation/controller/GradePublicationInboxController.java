package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.AuthorizeGradeItemsRequest;
import com.red_escuela.backend.evaluation.dto.AuthorizedGradeItemsSummary;
import com.red_escuela.backend.evaluation.dto.GradePublicationDetailRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationHistoryRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxFilter;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxSummary;
import com.red_escuela.backend.evaluation.dto.GradePublicationSlotRequest;
import com.red_escuela.backend.evaluation.usecase.gradepublication.AuthorizeGradeItemsCommand;
import com.red_escuela.backend.evaluation.usecase.gradepublication.AuthorizeGradeItemsUseCase;
import com.red_escuela.backend.evaluation.usecase.gradepublication.ReadGradePublicationInboxUseCase;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class GradePublicationInboxController {

    private final ReadGradePublicationInboxUseCase readUseCase;
    private final AuthorizeGradeItemsUseCase authorizeUseCase;
    private final CurrentActorFinder currentActorFinder;

    public GradePublicationInboxController(ReadGradePublicationInboxUseCase readUseCase,
                                           AuthorizeGradeItemsUseCase authorizeUseCase,
                                           CurrentActorFinder currentActorFinder) {
        this.readUseCase = readUseCase;
        this.authorizeUseCase = authorizeUseCase;
        this.currentActorFinder = currentActorFinder;
    }

    @GetMapping("/grade-publication/inbox/summary")
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public GradePublicationInboxSummary summary() {
        return readUseCase.summary();
    }

    @GetMapping("/grade-publication/inbox")
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public List<GradePublicationInboxRow> pending(GradePublicationInboxFilter filter) {
        return readUseCase.pending(filter);
    }

    @GetMapping("/grade-publication/inbox/detail")
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public List<GradePublicationDetailRow> detail(@Valid GradePublicationSlotRequest slot) {
        return readUseCase.detail(slot);
    }

    @GetMapping("/grade-publication/inbox/history")
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public List<GradePublicationHistoryRow> history(@Valid GradePublicationSlotRequest slot) {
        return readUseCase.history(slot);
    }

    @PostMapping("/grade-publication/inbox/authorize")
    @ResponseStatus(HttpStatus.OK)
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public AuthorizedGradeItemsSummary authorizeAll(@Valid @RequestBody AuthorizeGradeItemsRequest request) {
        return authorizeUseCase.authorizeAll(new AuthorizeGradeItemsCommand(currentActorFinder.currentPersonId(), request));
    }
}
