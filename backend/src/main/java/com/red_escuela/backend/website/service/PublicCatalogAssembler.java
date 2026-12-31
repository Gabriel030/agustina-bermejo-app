package com.red_escuela.backend.website.service;

import com.red_escuela.backend.academicstructure.api.PublicOffering;
import com.red_escuela.backend.academicstructure.api.PublicOfferingFinder;
import com.red_escuela.backend.shared.storage.OfferingImagePaths;
import com.red_escuela.backend.website.domain.CatalogOffering;
import com.red_escuela.backend.website.domain.CatalogOfferingType;
import com.red_escuela.backend.website.domain.PublicCatalog;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

@Service
public class PublicCatalogAssembler {

    private static final int SCHEMA_VERSION = 1;

    private final PublicOfferingFinder publicOfferingFinder;
    private final Clock clock;

    public PublicCatalogAssembler(PublicOfferingFinder publicOfferingFinder, Clock clock) {
        this.publicOfferingFinder = publicOfferingFinder;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PublicCatalog assemblePublicCatalog() {
        List<CatalogOffering> offerings = Stream.concat(
                        offeringsOf(CatalogOfferingType.PROGRAM, publicOfferingFinder.findPublishedPrograms()),
                        offeringsOf(CatalogOfferingType.COURSE, publicOfferingFinder.findPublishedCourses()))
                .toList();
        return new PublicCatalog(SCHEMA_VERSION, Instant.now(clock), offerings);
    }

    private Stream<CatalogOffering> offeringsOf(CatalogOfferingType type, List<PublicOffering> published) {
        return published.stream().map(offering -> new CatalogOffering(type, offering.id(), offering.name(),
                offering.area(), offering.teachingMode(), OfferingImagePaths.publicUrlOf(offering.imagePath())));
    }
}
