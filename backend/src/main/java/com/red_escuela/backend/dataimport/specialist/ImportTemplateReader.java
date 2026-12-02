package com.red_escuela.backend.dataimport.specialist;

import com.red_escuela.backend.dataimport.domain.ImportEntityType;
import com.red_escuela.backend.dataimport.dto.ImportFileDownload;
import com.red_escuela.backend.dataimport.exception.ImportFileUnreadableException;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ImportTemplateReader {
    private static final long TEMPLATE_AUDIT_ENTITY_ID = 0L;
    private static final byte[] BOM = "﻿".getBytes(StandardCharsets.UTF_8);

    private final AuditTrail auditTrail;

    public ImportTemplateReader(AuditTrail auditTrail) {
        this.auditTrail = auditTrail;
    }

    @Transactional
    public ImportFileDownload read(ImportEntityType type) {
        try (InputStream stream = new ClassPathResource("dataimport/templates/" + type.name() + ".csv").getInputStream()) {
            byte[] body = stream.readAllBytes();
            byte[] content = new byte[BOM.length + body.length];
            System.arraycopy(BOM, 0, content, 0, BOM.length);
            System.arraycopy(body, 0, content, BOM.length, body.length);
            String fileName = "plantilla-" + type.name().toLowerCase(Locale.ROOT).replace('_', '-') + ".csv";
            auditTrail.record(new AuditRecord(AuditAction.DATA_IMPORT_TEMPLATE_DOWNLOADED, AuditEntityType.DATA_IMPORT_TEMPLATE,
                    TEMPLATE_AUDIT_ENTITY_ID, null, fileName, null));
            return new ImportFileDownload(fileName, content);
        } catch (IOException e) {
            throw new ImportFileUnreadableException();
        }
    }
}
