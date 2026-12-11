package com.red_escuela.backend.academicrecord.usecase;

import com.red_escuela.backend.academicrecord.dto.PeopleSearchAccessResponse;
import com.red_escuela.backend.academicrecord.dto.PeopleSearchGroupResponse;
import com.red_escuela.backend.academicrecord.dto.PeopleSearchResponse;
import com.red_escuela.backend.academicrecord.specialist.PeopleSearchPermissions;
import com.red_escuela.backend.academicrecord.specialist.PeopleSearchReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SearchPeopleService implements SearchPeopleUseCase {

    private static final int MIN_QUERY_LENGTH = 2;

    private final PeopleSearchPermissions permissions;
    private final PeopleSearchReader reader;

    public SearchPeopleService(PeopleSearchPermissions permissions, PeopleSearchReader reader) {
        this.permissions = permissions;
        this.reader = reader;
    }

    @Override
    public PeopleSearchResponse search(String query) {
        PeopleSearchAccessResponse access = permissions.ofCurrentActor();
        String trimmed = query == null ? "" : query.trim();
        if (trimmed.length() < MIN_QUERY_LENGTH) {
            return new PeopleSearchResponse(
                    access.students() ? PeopleSearchGroupResponse.empty() : null,
                    access.prospects() ? PeopleSearchGroupResponse.empty() : null,
                    access.staff() ? PeopleSearchGroupResponse.empty() : null);
        }
        return reader.search(trimmed, access);
    }
}
