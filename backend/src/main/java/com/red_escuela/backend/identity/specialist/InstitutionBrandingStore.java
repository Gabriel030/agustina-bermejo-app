package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.domain.BrandedImage;
import com.red_escuela.backend.identity.domain.BrandingKind;
import com.red_escuela.backend.identity.dto.BrandingSummaryResponse;
import com.red_escuela.backend.identity.entity.InstitutionBranding;
import com.red_escuela.backend.identity.exception.BrandingNotFoundException;
import com.red_escuela.backend.identity.repository.InstitutionBrandingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class InstitutionBrandingStore {

    private final InstitutionBrandingRepository repository;
    private final BrandingImageValidator validator;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public InstitutionBrandingStore(
            InstitutionBrandingRepository repository, BrandingImageValidator validator, CurrentActorFinder currentActorFinder, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public void save(BrandingKind kind, byte[] content) {
        String contentType = validator.validate(kind, content);
        LocalDateTime now = LocalDateTime.now(clock);
        Long actorId = currentActorFinder.currentPersonId();
        InstitutionBranding existing = repository.findById(kind.name()).orElse(null);
        if (existing == null) {
            repository.save(InstitutionBranding.of(kind.name(), contentType, content, now, actorId));
        } else {
            existing.replace(contentType, content, now, actorId);
        }
    }

    @Transactional
    public void remove(BrandingKind kind) {
        repository.findById(kind.name()).ifPresent(repository::delete);
    }

    @Transactional(readOnly = true)
    public BrandingSummaryResponse summary() {
        List<InstitutionBranding> all = repository.findAll();
        long version = all.stream().mapToLong(item -> item.getUpdatedAt().toEpochSecond(ZoneOffset.UTC)).max().orElse(0L);
        return new BrandingSummaryResponse(has(all, BrandingKind.LIGHT), has(all, BrandingKind.DARK), has(all, BrandingKind.ICON), version);
    }

    @Transactional(readOnly = true)
    public BrandedImage read(BrandingKind kind, Integer size) {
        InstitutionBranding branding = repository.findById(kind.name()).orElseThrow(BrandingNotFoundException::new);
        if (kind == BrandingKind.ICON && size != null) {
            return new BrandedImage("image/png", resizedPng(branding.getContent(), size));
        }
        return new BrandedImage(branding.getContentType(), branding.getContent());
    }

    private static boolean has(List<InstitutionBranding> all, BrandingKind kind) {
        return all.stream().anyMatch(item -> item.getKind().equals(kind.name()));
    }

    private static byte[] resizedPng(byte[] original, int side) {
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(original));
            BufferedImage target = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
            var graphics = target.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.drawImage(source.getScaledInstance(side, side, Image.SCALE_SMOOTH), 0, 0, null);
            graphics.dispose();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(target, "png", out);
            return out.toByteArray();
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
