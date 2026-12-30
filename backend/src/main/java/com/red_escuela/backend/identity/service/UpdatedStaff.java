package com.red_escuela.backend.identity.service;

import java.util.List;
import com.red_escuela.backend.identity.entity.Person;

public record UpdatedStaff(Person person, List<String> roles) {
}
