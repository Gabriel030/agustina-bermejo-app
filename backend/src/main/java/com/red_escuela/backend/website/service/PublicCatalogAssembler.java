package com.red_escuela.backend.website.service;

import com.red_escuela.backend.shared.storage.OfferingImagePaths;
import com.red_escuela.backend.academicstructure.api.PublicOffering;
import com.red_escuela.backend.academicstructure.api.PublicOfferingFinder;
import com.red_escuela.backend.website.domain.CatalogAvailability;
import com.red_escuela.backend.website.domain.CatalogAvailabilityStatus;
import com.red_escuela.backend.website.domain.CatalogDuration;
import com.red_escuela.backend.website.domain.CatalogOffering;
import com.red_escuela.backend.website.domain.CatalogOfferingType;
import com.red_escuela.backend.website.domain.CatalogPrice;
import com.red_escuela.backend.website.domain.CatalogSite;
import com.red_escuela.backend.website.domain.CatalogStartDate;
import com.red_escuela.backend.website.domain.CatalogStudyPlanEntry;
import com.red_escuela.backend.website.domain.PublicCatalog;
import com.red_escuela.backend.website.domain.WebsiteSettingsData;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class PublicCatalogAssembler {

    private static final int SCHEMA_VERSION = 1;

    private final PublicOfferingFinder publicOfferingFinder;
    private final WebsiteSettingsFinder websiteSettingsFinder;
    private final Clock clock;

    public PublicCatalogAssembler(PublicOfferingFinder publicOfferingFinder,
                                  WebsiteSettingsFinder websiteSettingsFinder, Clock clock) {
        this.publicOfferingFinder = publicOfferingFinder;
        this.websiteSettingsFinder = websiteSettingsFinder;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PublicCatalog assemblePublicCatalog() {
        Optional<WebsiteSettingsData> settings = websiteSettingsFinder.findWebsiteSettings();
        boolean showPrices = settings.map(WebsiteSettingsData::showPrices).orElse(false);
        List<CatalogOffering> offerings = Stream.concat(
                        offeringsOf(CatalogOfferingType.PROGRAM, publicOfferingFinder.findPublishedPrograms(), showPrices),
                        offeringsOf(CatalogOfferingType.COURSE, publicOfferingFinder.findPublishedCourses(), showPrices))
                .toList();
        return new PublicCatalog(SCHEMA_VERSION, Instant.now(clock), settings.map(CatalogSite::of).orElse(null),
                offerings);
    }

    private Stream<CatalogOffering> offeringsOf(CatalogOfferingType type, List<PublicOffering> published,
                                                boolean showPrices) {
        return published.stream().map(offering -> new CatalogOffering(type, offering.id(), offering.name(),
                offering.area(), offering.teachingMode(), OfferingImagePaths.publicUrlOf(offering.imagePath()),
                offering.awardedTitle(), offering.requirements(),
                new CatalogDuration(offering.durationMonths(), offering.totalHours()),
                showPrices ? priceOf(offering) : null, availabilityOf(offering),
                offering.startDates().stream()
                        .map(start -> new CatalogStartDate(start.date(), start.endDate(), start.schedule()))
                        .toList(),
                offering.studyPlan().stream()
                        .map(entry -> new CatalogStudyPlanEntry(entry.year(), entry.term(), entry.subject(),
                                entry.hours(), entry.requires()))
                        .toList()));
    }

    private static CatalogPrice priceOf(PublicOffering offering) {
        if (offering.tuition() == null && offering.enrollmentFee() == null) {
            return null;
        }
        return new CatalogPrice(offering.tuition(), offering.enrollmentFee());
    }

    private static CatalogAvailability availabilityOf(PublicOffering offering) {
        if (offering.admissionOpen() == null) {
            return null;
        }
        return new CatalogAvailability(
                offering.admissionOpen() ? CatalogAvailabilityStatus.OPEN : CatalogAvailabilityStatus.CLOSED, null);
    }
}
