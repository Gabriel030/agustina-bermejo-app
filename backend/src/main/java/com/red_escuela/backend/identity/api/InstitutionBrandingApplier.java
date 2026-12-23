package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.policy.BrandingKind;
import com.red_escuela.backend.identity.entity.InstitutionBranding;
import com.red_escuela.backend.identity.policy.BrandingImageValidator;
import com.red_escuela.backend.identity.policy.BrandingKind;
import com.red_escuela.backend.identity.repository.InstitutionBrandingRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class InstitutionBrandingApplier {

    private final InstitutionBrandingRepository repository;
    private final BrandingImageValidator validator = new BrandingImageValidator();
    private final Clock clock;

    public InstitutionBrandingApplier(InstitutionBrandingRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public String validate(String kindCode, byte[] content) {
        return validator.validate(BrandingKind.valueOf(kindCode), content);
    }

    @Transactional
    public void apply(String kindCode, byte[] content) {
        upsert(BrandingKind.valueOf(kindCode), content, null);
    }

    @Transactional
    public void upsert(BrandingKind kind, byte[] content, Long actorId) {
        String contentType = validator.validate(kind, content);
        LocalDateTime now = LocalDateTime.now(clock);
        InstitutionBranding existing = repository.findById(kind.name()).orElse(null);
        if (existing == null) {
            repository.save(InstitutionBranding.of(kind.name(), contentType, content, now, actorId));
        } else {
            existing.replace(contentType, content, now, actorId);
        }
    }

    @Transactional
    public void remove(String kindCode) {
        repository.findById(BrandingKind.valueOf(kindCode).name()).ifPresent(repository::delete);
    }
}
