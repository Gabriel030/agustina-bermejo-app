package com.red_escuela.backend.identity.usecase.staff;

import java.util.List;

public interface ListStaffUseCase {
    List<StaffListItem> list(ListStaffCommand command);
}
