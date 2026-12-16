package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.MyTaskGridFilter;
import com.red_escuela.backend.enrollment.dto.MyTaskSort;

public record ListMyProspectTasksCommand(MyTaskGridFilter filter, MyTaskSort sort, int page, int size) {
}
