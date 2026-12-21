package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.enrollment.dto.ProspectContactFacetsResponse;
import com.red_escuela.backend.enrollment.dto.ProspectContactGridFilter;
import com.red_escuela.backend.enrollment.dto.ProspectContactListItemResponse;
import com.red_escuela.backend.enrollment.dto.ProspectContactSort;
import com.red_escuela.backend.enrollment.entity.ContactType;
import com.red_escuela.backend.enrollment.usecase.prospect.GetProspectContactFacetsCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.GetProspectContactFacetsUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.SearchProspectContactsCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.SearchProspectContactsUseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RequiresModule(RequiresModule.CRM)
@RestController
public class ProspectContactGridController {

    private final SearchProspectContactsUseCase searchProspectContacts;
    private final GetProspectContactFacetsUseCase getProspectContactFacets;

    public ProspectContactGridController(SearchProspectContactsUseCase searchProspectContacts,
                                         GetProspectContactFacetsUseCase getProspectContactFacets) {
        this.searchProspectContacts = searchProspectContacts;
        this.getProspectContactFacets = getProspectContactFacets;
    }

    @GetMapping("/prospect-contacts")
    @RequiresPermission(code = "enrollment.read_prospects")
    public PageResponse<ProspectContactListItemResponse> listContacts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String prospectName,
            @RequestParam(required = false) String note,
            @RequestParam(required = false) List<ContactType> types,
            @RequestParam(required = false) List<Long> authorPersonIds,
            @RequestParam(required = false) Boolean systemAuthored,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdTo,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return searchProspectContacts.search(new SearchProspectContactsCommand(ProspectContactGridFilter.of(search,
                prospectName, note, types, authorPersonIds, systemAuthored, createdFrom, createdTo),
                ProspectContactSort.parse(sort), page, size));
    }

    @GetMapping("/prospect-contacts/facets")
    @RequiresPermission(code = "enrollment.read_prospects")
    public ProspectContactFacetsResponse getFacets(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String prospectName,
            @RequestParam(required = false) String note,
            @RequestParam(required = false) List<ContactType> types,
            @RequestParam(required = false) List<Long> authorPersonIds,
            @RequestParam(required = false) Boolean systemAuthored,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdTo,
            @RequestParam(required = false) String authorQuery,
            @RequestParam(required = false) Integer limit) {
        return getProspectContactFacets.getProspectContactFacets(new GetProspectContactFacetsCommand(
                ProspectContactGridFilter.of(search, prospectName, note, types, authorPersonIds, systemAuthored, createdFrom,
                        createdTo), authorQuery, limit));
    }
}
