package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.AcademicResolutionRequest;
import com.red_escuela.backend.academicstructure.dto.AcademicResolutionResponse;
import com.red_escuela.backend.academicstructure.usecase.academicresolution.CreateAcademicResolutionUseCase;
import com.red_escuela.backend.academicstructure.usecase.academicresolution.GetAcademicResolutionUseCase;
import com.red_escuela.backend.academicstructure.usecase.academicresolution.ListAcademicResolutionsUseCase;
import com.red_escuela.backend.academicstructure.usecase.academicresolution.UpdateAcademicResolutionUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/academic-resolutions")
public class AcademicResolutionController {

    private final CreateAcademicResolutionUseCase createAcademicResolutionUseCase;
    private final UpdateAcademicResolutionUseCase updateAcademicResolutionUseCase;
    private final ListAcademicResolutionsUseCase listAcademicResolutionsUseCase;
    private final GetAcademicResolutionUseCase getAcademicResolutionUseCase;

    public AcademicResolutionController(CreateAcademicResolutionUseCase createAcademicResolutionUseCase,
                                        UpdateAcademicResolutionUseCase updateAcademicResolutionUseCase,
                                        ListAcademicResolutionsUseCase listAcademicResolutionsUseCase,
                                        GetAcademicResolutionUseCase getAcademicResolutionUseCase) {
        this.createAcademicResolutionUseCase = createAcademicResolutionUseCase;
        this.updateAcademicResolutionUseCase = updateAcademicResolutionUseCase;
        this.listAcademicResolutionsUseCase = listAcademicResolutionsUseCase;
        this.getAcademicResolutionUseCase = getAcademicResolutionUseCase;
    }

    @GetMapping
    @RequiresPermission(code = "academicstructure.resolution_view")
    public List<AcademicResolutionResponse> list() {
        return listAcademicResolutionsUseCase.listAcademicResolutions();
    }

    @GetMapping("/{id}")
    @RequiresPermission(code = "academicstructure.resolution_view")
    public AcademicResolutionResponse get(@PathVariable Long id) {
        return getAcademicResolutionUseCase.getAcademicResolution(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "academicstructure.resolution_manage")
    public AcademicResolutionResponse create(@Valid @RequestBody AcademicResolutionRequest request) {
        return createAcademicResolutionUseCase.createAcademicResolution(request);
    }

    @PutMapping("/{id}")
    @RequiresPermission(code = "academicstructure.resolution_manage")
    public AcademicResolutionResponse update(@PathVariable Long id, @Valid @RequestBody AcademicResolutionRequest request) {
        return updateAcademicResolutionUseCase.updateAcademicResolution(id, request);
    }
}
