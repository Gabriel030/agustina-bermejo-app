package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.dto.StaffSectionsResponse;

public interface GetStaffSectionsUseCase {
    StaffSectionsResponse getStaffSections(Long personId);
}
