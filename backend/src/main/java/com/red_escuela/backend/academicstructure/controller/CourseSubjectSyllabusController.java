package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.domain.SyllabusOriginKind;
import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.academicstructure.dto.AssociateSyllabusRequest;
import com.red_escuela.backend.academicstructure.dto.SyllabusDraftRequest;
import com.red_escuela.backend.academicstructure.dto.SyllabusVersionResponse;
import com.red_escuela.backend.academicstructure.dto.SyllabusViewResponse;
import com.red_escuela.backend.academicstructure.usecase.syllabus.AssociateSyllabusCommand;
import com.red_escuela.backend.academicstructure.usecase.syllabus.AssociateSyllabusUseCase;
import com.red_escuela.backend.academicstructure.usecase.syllabus.CreateSyllabusDraftFromCurrentUseCase;
import com.red_escuela.backend.academicstructure.usecase.syllabus.DiscardSyllabusDraftUseCase;
import com.red_escuela.backend.academicstructure.usecase.syllabus.DissociateSyllabusCommand;
import com.red_escuela.backend.academicstructure.usecase.syllabus.DissociateSyllabusUseCase;
import com.red_escuela.backend.academicstructure.usecase.syllabus.GetSyllabusUseCase;
import com.red_escuela.backend.academicstructure.usecase.syllabus.GetSyllabusVersionCommand;
import com.red_escuela.backend.academicstructure.usecase.syllabus.GetSyllabusVersionUseCase;
import com.red_escuela.backend.academicstructure.usecase.syllabus.PublishSyllabusDraftUseCase;
import com.red_escuela.backend.academicstructure.usecase.syllabus.SaveSyllabusDraftCommand;
import com.red_escuela.backend.academicstructure.usecase.syllabus.SaveSyllabusDraftUseCase;
import com.red_escuela.backend.shared.permission.OpenToAuthenticated;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/course-subjects/{id}/syllabus")
public class CourseSubjectSyllabusController {

    private final GetSyllabusUseCase getSyllabusUseCase;
    private final GetSyllabusVersionUseCase getSyllabusVersionUseCase;
    private final SaveSyllabusDraftUseCase saveSyllabusDraftUseCase;
    private final CreateSyllabusDraftFromCurrentUseCase createSyllabusDraftFromCurrentUseCase;
    private final PublishSyllabusDraftUseCase publishSyllabusDraftUseCase;
    private final DiscardSyllabusDraftUseCase discardSyllabusDraftUseCase;
    private final AssociateSyllabusUseCase associateSyllabusUseCase;
    private final DissociateSyllabusUseCase dissociateSyllabusUseCase;

    public CourseSubjectSyllabusController(GetSyllabusUseCase getSyllabusUseCase,
                                    GetSyllabusVersionUseCase getSyllabusVersionUseCase,
                                    SaveSyllabusDraftUseCase saveSyllabusDraftUseCase,
                                    CreateSyllabusDraftFromCurrentUseCase createSyllabusDraftFromCurrentUseCase,
                                    PublishSyllabusDraftUseCase publishSyllabusDraftUseCase,
                                    DiscardSyllabusDraftUseCase discardSyllabusDraftUseCase,
                                    AssociateSyllabusUseCase associateSyllabusUseCase,
                                    DissociateSyllabusUseCase dissociateSyllabusUseCase) {
        this.getSyllabusUseCase = getSyllabusUseCase;
        this.getSyllabusVersionUseCase = getSyllabusVersionUseCase;
        this.saveSyllabusDraftUseCase = saveSyllabusDraftUseCase;
        this.createSyllabusDraftFromCurrentUseCase = createSyllabusDraftFromCurrentUseCase;
        this.publishSyllabusDraftUseCase = publishSyllabusDraftUseCase;
        this.discardSyllabusDraftUseCase = discardSyllabusDraftUseCase;
        this.associateSyllabusUseCase = associateSyllabusUseCase;
        this.dissociateSyllabusUseCase = dissociateSyllabusUseCase;
    }

    private static SyllabusOwnerReference owner(Long id) {
        return SyllabusOwnerReference.of(SyllabusOriginKind.COURSE_SUBJECT, id);
    }

    @OpenToAuthenticated
    @GetMapping
    public SyllabusViewResponse get(@PathVariable Long id) {
        return getSyllabusUseCase.getSyllabus(owner(id));
    }

    @OpenToAuthenticated
    @GetMapping("/versions/{number}")
    public SyllabusVersionResponse getVersion(@PathVariable Long id, @PathVariable int number) {
        return getSyllabusVersionUseCase.getSyllabusVersion(new GetSyllabusVersionCommand(owner(id), number));
    }

    @PutMapping("/draft")
    @RequiresPermission(code = "academicstructure.manage_courses")
    public SyllabusVersionResponse saveDraft(@PathVariable Long id, @Valid @RequestBody SyllabusDraftRequest request) {
        return saveSyllabusDraftUseCase.saveSyllabusDraft(new SaveSyllabusDraftCommand(owner(id), request.toContent()));
    }

    @DeleteMapping("/draft")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.manage_courses")
    public void discardDraft(@PathVariable Long id) {
        discardSyllabusDraftUseCase.discardSyllabusDraft(owner(id));
    }

    @PostMapping("/draft-from-current")
    @RequiresPermission(code = "academicstructure.manage_courses")
    public SyllabusVersionResponse createDraftFromCurrent(@PathVariable Long id) {
        return createSyllabusDraftFromCurrentUseCase.createSyllabusDraftFromCurrent(owner(id));
    }

    @PostMapping("/publish")
    @RequiresPermission(code = "academicstructure.manage_courses")
    public SyllabusVersionResponse publish(@PathVariable Long id) {
        return publishSyllabusDraftUseCase.publishSyllabusDraft(owner(id));
    }

    @PutMapping("/association")
    @RequiresPermission(code = "academicstructure.manage_courses")
    public SyllabusViewResponse associate(@PathVariable Long id, @Valid @RequestBody AssociateSyllabusRequest request) {
        return associateSyllabusUseCase.associateSyllabus(new AssociateSyllabusCommand(owner(id), request.sourceId()));
    }

    @DeleteMapping("/association")
    @RequiresPermission(code = "academicstructure.manage_courses")
    public SyllabusViewResponse dissociate(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean copyCurrent) {
        return dissociateSyllabusUseCase.dissociateSyllabus(new DissociateSyllabusCommand(owner(id), copyCurrent));
    }
}
