package com.red_escuela.backend.shared.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    private static final byte[] PDF = "%PDF-1.4 body".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
    private static final byte[] HTML = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path uploads;

    private FileStorageService storage;

    @BeforeEach
    void setUp() {
        storage = new FileStorageService(uploads.toString());
    }

    @Test
    void htmlDeclaredAsPdfIsRejectedAndNothingIsWritten() throws IOException {
        MockMultipartFile disguised = new MockMultipartFile("file", "a.pdf", "application/pdf", HTML);

        assertThatThrownBy(() -> storage.store(1L, "docs", disguised)).isInstanceOf(UnsupportedFileTypeException.class);
        assertThat(filesUnder(uploads)).isEmpty();
    }

    @Test
    void aPdfDeclaredAsPngIsRejected() {
        MockMultipartFile mismatched = new MockMultipartFile("file", "a.png", "image/png", PDF);

        assertThatThrownBy(() -> storage.store(1L, "docs", mismatched)).isInstanceOf(UnsupportedFileTypeException.class);
    }

    @Test
    void anEmptyFileIsRejected() {
        MockMultipartFile empty = new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[0]);

        assertThatThrownBy(() -> storage.store(1L, "docs", empty)).isInstanceOf(UnsupportedFileTypeException.class);
    }

    @Test
    void aDeclaredTypeOutsideTheAllowListIsRejected() {
        MockMultipartFile html = new MockMultipartFile("file", "a.html", "text/html", HTML);

        assertThatThrownBy(() -> storage.store(1L, "docs", html)).isInstanceOf(UnsupportedFileTypeException.class);
    }

    @Test
    void genuinePdfJpegAndPngAreStoredWithTheirExtension() {
        String pdf = storage.store(1L, "docs", new MockMultipartFile("file", "a.pdf", "application/pdf", PDF));
        String jpeg = storage.store(1L, "docs", new MockMultipartFile("file", "a.jpg", "image/jpeg", JPEG));
        String png = storage.store(1L, "docs", new MockMultipartFile("file", "a.png", "image/png", PNG));

        assertThat(pdf).endsWith(".pdf");
        assertThat(jpeg).endsWith(".jpg");
        assertThat(png).endsWith(".png");
        assertThat(storage.exists(pdf)).isTrue();
    }

    @Test
    void avatarWithSpoofedContentTypeIsRejected() {
        MockMultipartFile disguised = new MockMultipartFile("file", "a.png", "image/png", HTML);

        assertThatThrownBy(() -> storage.storeAvatar(1L, disguised)).isInstanceOf(UnsupportedFileTypeException.class);
    }

    @Test
    void genuineAvatarIsStored() throws IOException {
        assertThat(storage.storeAvatar(1L, new MockMultipartFile("file", "a.png", "image/png", image("png", 512, 512)))).endsWith(".png");
        assertThat(storage.storeAvatar(1L, new MockMultipartFile("file", "a.jpg", "image/jpeg", image("jpg", 512, 512)))).endsWith(".jpg");
    }

    @Test
    void avatarWithOnlyTheMagicBytesIsRejectedAndNothingIsWritten() throws IOException {
        MockMultipartFile fake = new MockMultipartFile("file", "a.png", "image/png", PNG);

        assertThatThrownBy(() -> storage.storeAvatar(1L, fake)).isInstanceOf(InvalidImageException.class);
        assertThat(filesUnder(uploads)).isEmpty();
    }

    @Test
    void truncatedAvatarIsRejected() throws IOException {
        byte[] whole = image("png", 512, 512);
        byte[] truncated = java.util.Arrays.copyOf(whole, Math.max(40, whole.length / 2));

        assertThatThrownBy(() -> storage.storeAvatar(1L, new MockMultipartFile("file", "a.png", "image/png", truncated)))
                .isInstanceOf(InvalidImageException.class);
    }

    @Test
    void avatarSmallerThanTheMinimumSideIsRejected() throws IOException {
        byte[] tiny = image("png", 63, 200);

        assertThatThrownBy(() -> storage.storeAvatar(1L, new MockMultipartFile("file", "a.png", "image/png", tiny)))
                .isInstanceOf(InvalidImageException.class);
    }

    @Test
    void avatarLargerThanTheMaximumSideIsRejected() throws IOException {
        byte[] huge = image("png", 4097, 64);

        assertThatThrownBy(() -> storage.storeAvatar(1L, new MockMultipartFile("file", "a.png", "image/png", huge)))
                .isInstanceOf(InvalidImageException.class);
    }

    @Test
    void avatarOnTheSideLimitsIsAccepted() throws IOException {
        assertThat(storage.storeAvatar(1L, new MockMultipartFile("file", "a.png", "image/png", image("png", 64, 4096)))).endsWith(".png");
    }

    @Test
    void pngDeclaredAsJpegIsRejected() throws IOException {
        byte[] png = image("png", 128, 128);

        assertThatThrownBy(() -> storage.storeAvatar(1L, new MockMultipartFile("file", "a.jpg", "image/jpeg", png)))
                .isInstanceOf(UnsupportedFileTypeException.class);
    }

    @Test
    void qrWithSpoofedContentTypeIsRejected() {
        MockMultipartFile disguised = new MockMultipartFile("file", "q.jpg", "image/jpeg", HTML);

        assertThatThrownBy(() -> storage.storeQr(disguised)).isInstanceOf(UnsupportedFileTypeException.class);
    }

    @Test
    void genuineQrIsStored() {
        assertThat(storage.storeQr(new MockMultipartFile("file", "q.jpg", "image/jpeg", QrImageFixtures.squareJpeg(200)))).endsWith(".jpg");
    }

    @Test
    void qrNotSquareIsRejected() {
        MockMultipartFile wide = new MockMultipartFile("file", "q.png", "image/png", QrImageFixtures.png(300, 200));

        assertThatThrownBy(() -> storage.storeQr(wide)).isInstanceOf(InvalidQrImageException.class);
    }

    @Test
    void qrSmallerThanTwoHundredPixelsIsRejected() {
        MockMultipartFile tiny = new MockMultipartFile("file", "q.png", "image/png", QrImageFixtures.squarePng(199));

        assertThatThrownBy(() -> storage.storeQr(tiny)).isInstanceOf(InvalidQrImageException.class);
    }

    @Test
    void qrLargerThanTwoMegabytesIsRejected() {
        byte[] oversized = new byte[2 * 1024 * 1024 + 1];
        byte[] png = QrImageFixtures.squarePng(200);
        System.arraycopy(png, 0, oversized, 0, png.length);
        MockMultipartFile big = new MockMultipartFile("file", "q.png", "image/png", oversized);

        assertThatThrownBy(() -> storage.storeQr(big)).isInstanceOf(InvalidQrImageException.class);
    }

    private static byte[] image(String format, int width, int height) throws IOException {
        BufferedImage picture = new BufferedImage(width, height, "jpg".equals(format) ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_BYTE_BINARY);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(picture, format, out);
        return out.toByteArray();
    }

    @Test
    void feedbackImageIsStoredUnderTheSubmissionFolderWithUuidNameAndRealExtension() throws IOException {
        java.util.UUID submissionId = java.util.UUID.randomUUID();
        MockMultipartFile jpegDeclaredAsPng = new MockMultipartFile("images", "captura-de-juan.png", "image/png", JPEG);

        StoredFeedbackImage stored = storage.storeFeedbackImage(submissionId, jpegDeclaredAsPng);

        assertThat(stored.contentType()).isEqualTo("image/jpeg");
        assertThat(stored.relativePath()).startsWith("feedback" + java.io.File.separator + submissionId + java.io.File.separator)
                .endsWith(".jpg").doesNotContain("captura-de-juan");
        assertThat(stored.sizeBytes()).isEqualTo(JPEG.length);
        assertThat(stored.sha256()).hasSize(64);
        assertThat(Files.readAllBytes(uploads.resolve(stored.relativePath()))).isEqualTo(JPEG);
    }

    @Test
    void feedbackPngIsStoredWithPngExtension() {
        StoredFeedbackImage stored = storage.storeFeedbackImage(java.util.UUID.randomUUID(), new MockMultipartFile("images", "a.jpg", "image/jpeg", PNG));

        assertThat(stored.contentType()).isEqualTo("image/png");
        assertThat(stored.relativePath()).endsWith(".png");
    }

    @Test
    void feedbackImageFromRawBytesIsStoredByRealSignatureIgnoringTheDeclaredType() throws IOException {
        java.util.UUID feedbackId = java.util.UUID.randomUUID();

        StoredFeedbackImage stored = storage.storeFeedbackImage(feedbackId, JPEG, "image/png");

        assertThat(stored.contentType()).isEqualTo("image/jpeg");
        assertThat(stored.relativePath()).startsWith("feedback" + java.io.File.separator + feedbackId + java.io.File.separator).endsWith(".jpg");
        assertThat(Files.readAllBytes(uploads.resolve(stored.relativePath()))).isEqualTo(JPEG);
    }

    @Test
    void feedbackImageFromRawBytesRejectsContentThatIsNotAnImage() throws IOException {
        assertThatThrownBy(() -> storage.storeFeedbackImage(java.util.UUID.randomUUID(), PDF, "image/png")).isInstanceOf(UnsupportedFileTypeException.class);
        assertThat(filesUnder(uploads)).isEmpty();
    }

    @Test
    void feedbackImageRejectsSvgPdfHtmlAndEmptyContentAndWritesNothing() throws IOException {
        byte[] svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"/>".getBytes(StandardCharsets.UTF_8);
        for (byte[] content : new byte[][]{svg, PDF, HTML, new byte[0]}) {
            MockMultipartFile file = new MockMultipartFile("images", "a.png", "image/png", content);

            assertThatThrownBy(() -> storage.storeFeedbackImage(java.util.UUID.randomUUID(), file)).isInstanceOf(UnsupportedFileTypeException.class);
        }
        assertThat(filesUnder(uploads)).isEmpty();
    }

    private static Stream<Path> walk(Path root) throws IOException {
        return Files.walk(root).filter(Files::isRegularFile);
    }

    private static java.util.List<Path> filesUnder(Path root) throws IOException {
        try (Stream<Path> files = walk(root)) {
            return files.toList();
        }
    }
}
