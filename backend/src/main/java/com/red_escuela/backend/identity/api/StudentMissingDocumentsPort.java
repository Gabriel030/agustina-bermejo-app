package com.red_escuela.backend.identity.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface StudentMissingDocumentsPort {
    Map<Long, List<String>> missingRequiredDocumentsByStudent(Collection<Long> studentIds);

    Set<Long> studentIdsWithEveryRequiredDocument();
}
