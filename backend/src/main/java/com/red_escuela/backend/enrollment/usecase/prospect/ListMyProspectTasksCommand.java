package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.MyProspectTaskFilter;

public record ListMyProspectTasksCommand(MyProspectTaskFilter filter, int page, int size) {
}
