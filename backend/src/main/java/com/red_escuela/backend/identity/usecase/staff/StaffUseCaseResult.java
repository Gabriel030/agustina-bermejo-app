package com.red_escuela.backend.identity.usecase.staff;

import java.util.List;
import com.red_escuela.backend.identity.entity.Person;

public record StaffUseCaseResult(Person person, List<String> roles) {
}
