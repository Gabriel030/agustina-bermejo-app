package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.dto.StaffSectionsResponse;
import com.red_escuela.backend.identity.specialist.StaffSectionsReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetStaffSectionsService implements GetStaffSectionsUseCase {
    private final StaffSectionsReader staffSectionsReader;

    public GetStaffSectionsService(StaffSectionsReader staffSectionsReader) {
        this.staffSectionsReader = staffSectionsReader;
    }

    @Override
    public StaffSectionsResponse getStaffSections(Long personId) {
        return staffSectionsReader.read(personId);
    }
}
