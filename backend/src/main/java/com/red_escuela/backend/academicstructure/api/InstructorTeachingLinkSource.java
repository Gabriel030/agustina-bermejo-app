package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.shared.scope.DataScopeLinkSource;
import com.red_escuela.backend.shared.scope.DataScopeLinks;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class InstructorTeachingLinkSource implements DataScopeLinkSource {

    private final InstructorActiveSectionsFinder instructorActiveSectionsFinder;

    public InstructorTeachingLinkSource(InstructorActiveSectionsFinder instructorActiveSectionsFinder) {
        this.instructorActiveSectionsFinder = instructorActiveSectionsFinder;
    }

    @Override
    public DataScopeLinks linksOf(Long personId) {
        List<CycleSectionRef> sections = instructorActiveSectionsFinder.findAllSectionsOfPerson(personId);
        return new DataScopeLinks(idsOfKind(sections, SectionKind.PROGRAM), idsOfKind(sections, SectionKind.COURSE), Set.of());
    }

    private Set<Long> idsOfKind(List<CycleSectionRef> sections, SectionKind kind) {
        return sections.stream()
                .filter(section -> section.kind() == kind)
                .map(CycleSectionRef::id)
                .collect(Collectors.toUnmodifiableSet());
    }
}
