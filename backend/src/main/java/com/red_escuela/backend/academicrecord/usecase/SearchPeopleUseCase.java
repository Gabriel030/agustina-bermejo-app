package com.red_escuela.backend.academicrecord.usecase;

import com.red_escuela.backend.academicrecord.dto.PeopleSearchResponse;

public interface SearchPeopleUseCase {

    PeopleSearchResponse search(String query);
}
