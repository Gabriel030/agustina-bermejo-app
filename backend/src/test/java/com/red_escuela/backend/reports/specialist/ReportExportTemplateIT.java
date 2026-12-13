package com.red_escuela.backend.reports.specialist;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.graduation.certificate.signatory.dto.SignatoryDocumentType;
import com.red_escuela.backend.graduation.certificate.signatory.entity.CertificateSignatory;
import com.red_escuela.backend.graduation.certificate.signatory.entity.CertificateSignatorySignature;
import com.red_escuela.backend.graduation.certificate.signatory.repository.CertificateSignatoryRepository;
import com.red_escuela.backend.graduation.certificate.signatory.repository.CertificateSignatorySignatureRepository;
import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.reports.exception.ReportSignatoriesDuplicatedException;
import com.red_escuela.backend.reports.exception.ReportSignatoryNotAvailableException;
import com.red_escuela.backend.reports.specialist.ReportExporter.ReportExportRequest;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportFrame;
import com.red_escuela.backend.shared.export.ExportPage;
import com.red_escuela.backend.shared.export.ExportedFile;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ReportExportTemplateIT extends AbstractIntegrationTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 11, 21, 5);

    @Autowired
    private CertificateSignatoryRepository signatoryRepository;
    @Autowired
    private CertificateSignatorySignatureRepository signatureRepository;
    @Autowired
    private ReportSignatoryResolver signatoryResolver;
    @Autowired
    private ReportSignatorySettingWriter settingWriter;
    @Autowired
    private ReportFrameBuilder frameBuilder;
    @Autowired
    private ReportExporter reportExporter;

    @BeforeEach
    void deactivateSeededSignatories() {
        signatoryRepository.findAll().forEach(seeded -> seeded.changeActive(false, NOW));
        signatoryRepository.flush();
    }

    private CertificateSignatory signatory(String name, String role, boolean active) {
        CertificateSignatory created = signatoryRepository.saveAndFlush(
                CertificateSignatory.create(name, role, EnumSet.of(SignatoryDocumentType.REPORT), NOW));
        if (!active) {
            created.changeActive(false, NOW);
            signatoryRepository.saveAndFlush(created);
        }
        return created;
    }

    private void signatureOf(CertificateSignatory signatory) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(200, 80, BufferedImage.TYPE_INT_RGB), "png", out);
        byte[] png = out.toByteArray();
        signatureRepository.saveAndFlush(CertificateSignatorySignature.builder().signatoryId(signatory.getId())
                .contentType("image/png").sizeBytes(png.length).widthPixels(200).heightPixels(80)
                .sha256("a".repeat(64)).content(png).uploadedAt(NOW).build());
    }

    private List<String> namesOf(ReportType type) {
        return signatoryResolver.resolve(type).stream().map(signer -> signer.name()).toList();
    }

    @Test
    void withoutConfigurationTheLegalRepresentativeAndTheDirectorSign() {
        signatory("Sofía Benítez", "Subdirectora", true);
        signatory("Pablo Ledesma", "Director", true);
        signatory("María Quiroga", "Representante legal", true);
        signatory("Hugo Roldán", "Representante legal", false);

        assertThat(namesOf(ReportType.STATUS_MATRIX)).containsExactly("María Quiroga", "Pablo Ledesma");
        assertThat(signatoryResolver.isConfigured(ReportType.STATUS_MATRIX)).isFalse();
    }

    @Test
    void eachReportTypeKeepsItsOwnSignersAndNullsGoBackToTheDefaults() {
        CertificateSignatory legal = signatory("María Quiroga", "Representante legal", true);
        CertificateSignatory director = signatory("Pablo Ledesma", "Director", true);
        CertificateSignatory subdirector = signatory("Sofía Benítez", "Subdirectora", true);

        settingWriter.replace(ReportType.AVERAGES, subdirector.getId(), director.getId());

        assertThat(namesOf(ReportType.AVERAGES)).containsExactly("Sofía Benítez", "Pablo Ledesma");
        assertThat(namesOf(ReportType.STATUS_MATRIX)).containsExactly("María Quiroga", "Pablo Ledesma");
        assertThat(signatoryResolver.isConfigured(ReportType.AVERAGES)).isTrue();

        settingWriter.replace(ReportType.AVERAGES, null, null);

        assertThat(signatoryResolver.isConfigured(ReportType.AVERAGES)).isFalse();
        assertThat(namesOf(ReportType.AVERAGES)).containsExactly(legal.getName(), director.getName());
    }

    @Test
    void aSignerWithoutTheReportAuthorizationIsNeitherOfferedNorAccepted() {
        CertificateSignatory certificatesOnly = signatoryRepository.saveAndFlush(CertificateSignatory.create(
                "Elena Paz", "Directora", EnumSet.of(SignatoryDocumentType.GRADUATION_APPROVAL), NOW));
        CertificateSignatory authorized = signatory("Pablo Ledesma", "Director", true);

        assertThat(namesOf(ReportType.GRADUATES)).containsExactly("Pablo Ledesma");
        assertThatThrownBy(() -> settingWriter.replace(ReportType.GRADUATES, certificatesOnly.getId(), authorized.getId()))
                .isInstanceOf(ReportSignatoryNotAvailableException.class);
    }

    @Test
    void aSingleSignerIsAccepted() {
        CertificateSignatory director = signatory("Pablo Ledesma", "Director", true);

        settingWriter.replace(ReportType.GRADUATES, director.getId(), null);

        assertThat(namesOf(ReportType.GRADUATES)).containsExactly("Pablo Ledesma");
    }

    @Test
    void duplicatedInactiveOrUnknownSignersAreRejected() {
        CertificateSignatory director = signatory("Pablo Ledesma", "Director", true);
        CertificateSignatory retired = signatory("Hugo Roldán", "Representante legal", false);

        assertThatThrownBy(() -> settingWriter.replace(ReportType.GRADUATES, director.getId(), director.getId()))
                .isInstanceOf(ReportSignatoriesDuplicatedException.class);
        assertThatThrownBy(() -> settingWriter.replace(ReportType.GRADUATES, director.getId(), retired.getId()))
                .isInstanceOf(ReportSignatoryNotAvailableException.class);
        assertThatThrownBy(() -> settingWriter.replace(ReportType.GRADUATES, director.getId(), -1L))
                .isInstanceOf(ReportSignatoryNotAvailableException.class);
    }

    @Test
    void signerThatWasDeactivatedAfterBeingChosenStopsSigning() {
        CertificateSignatory legal = signatory("María Quiroga", "Representante legal", true);
        CertificateSignatory director = signatory("Pablo Ledesma", "Director", true);
        settingWriter.replace(ReportType.AVERAGES, legal.getId(), director.getId());

        legal.changeActive(false, NOW);
        signatoryRepository.saveAndFlush(legal);

        assertThat(namesOf(ReportType.AVERAGES)).containsExactly("Pablo Ledesma");
    }

    @Test
    void frameCarriesTheLogoTheFiltersTheIssueTimeAndTheSignatureImages() throws Exception {
        CertificateSignatory legal = signatory("María Quiroga", "Representante legal", true);
        signatory("Pablo Ledesma", "Director", true);
        signatureOf(legal);

        ExportFrame frame = frameBuilder.build(ReportType.STATUS_MATRIX, "carrera=Teología");

        assertThat(frame.logoPng()).isNotEmpty();
        assertThat(frame.filtersDescription()).isEqualTo("carrera=Teología");
        assertThat(frame.issuedAt()).matches("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}");
        assertThat(frame.signers()).hasSize(2);
        assertThat(frame.signers().get(0).signaturePng()).isNotEmpty();
        assertThat(frame.signers().get(1).signaturePng()).isNull();
    }

    @Test
    void exportedPdfCarriesTheTemplateAndSharesTheRowLimitAndAuditOfEveryListing() throws Exception {
        CertificateSignatory legal = signatory("María Quiroga", "Representante legal", true);
        signatory("Pablo Ledesma", "Director", true);
        signatureOf(legal);

        ExportedFile file = reportExporter.export(new ReportExportRequest(ReportType.STUDENT_ROSTER,
                AuditEntityType.PROSPECT_LISTING, "nomina", List.of("Apellido", "Nombre"), ExportFormat.PDF, false,
                "carrera=Teología", (page, size) -> new ExportPage(List.of(List.of("Pérez", "Ana"), List.of("Gómez", "Luis")), 2)));

        assertThat(file.filename()).startsWith("nomina-").endsWith(".pdf");
        try (PDDocument document = Loader.loadPDF(file.content())) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Nómina de alumnos", "Filtros: carrera=Teología", "Emitido: ", "Pérez",
                    "María Quiroga", "Representante legal", "Pablo Ledesma", "Director");
        }
    }
}
