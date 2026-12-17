package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectContactGridFilter;
import com.red_escuela.backend.enrollment.dto.ProspectContactSort;

public record SearchProspectContactsCommand(ProspectContactGridFilter filter, ProspectContactSort sort, int page, int size) {
}
