package com.red_escuela.backend.shared.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "application/pdf", "pdf",
            "image/jpeg", "jpg",
            "image/png", "png"
    );

    private static final int AVATAR_MIN_SIDE_PIXELS = 64;
    private static final int IMAGE_MAX_SIDE_PIXELS = 4096;
    private static final int OFFERING_IMAGE_MIN_WIDTH_PIXELS = 320;
    private static final int OFFERING_IMAGE_MIN_HEIGHT_PIXELS = 180;

    private final Path uploadsDirectory;

    public FileStorageService(@Value("${app.uploads.directory}") String uploadsDirectory) {
        this.uploadsDirectory = Path.of(uploadsDirectory);
    }

    public String store(Long studentId, String carpeta, MultipartFile file) {
        String extension = ALLOWED_CONTENT_TYPES.get(declaredContentType(file));
        if (extension == null) {
            throw new UnsupportedFileTypeException(declaredContentType(file));
        }
        requireSignatureOf(extension, file);

        Path studentDirectory = uploadsDirectory.resolve("students").resolve(studentId.toString());
        try {
            Files.createDirectories(studentDirectory);
            String fileName = carpeta + "_" + UUID.randomUUID() + "." + extension;
            Path destination = studentDirectory.resolve(fileName);
            file.transferTo(destination);
            return uploadsDirectory.relativize(destination).toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String storeAvatar(Long personId, MultipartFile file) {
        String extension = switch (declaredContentType(file)) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            default -> throw new UnsupportedFileTypeException(declaredContentType(file));
        };
        requireSignatureOf(extension, file);
        requireDecodableAvatarImage(extension, file);
        Path dir = uploadsDirectory.resolve("avatars");
        try (InputStream content = file.getInputStream()) {
            Files.createDirectories(dir);
            Path dest = dir.resolve(personId + "_" + UUID.randomUUID() + "." + extension);
            Files.copy(content, dest, StandardCopyOption.REPLACE_EXISTING);
            return uploadsDirectory.relativize(dest).toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String storeOfferingImage(MultipartFile file) {
        String extension = switch (declaredContentType(file)) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            default -> throw new UnsupportedFileTypeException(declaredContentType(file));
        };
        requireSignatureOf(extension, file);
        if (!isDecodableImage(extension, file, OFFERING_IMAGE_MIN_WIDTH_PIXELS, OFFERING_IMAGE_MIN_HEIGHT_PIXELS)) {
            throw new InvalidImageException();
        }
        Path directory = uploadsDirectory.resolve(OfferingImagePaths.DIRECTORY);
        try (InputStream content = file.getInputStream()) {
            Files.createDirectories(directory);
            Path destination = directory.resolve(UUID.randomUUID() + "." + extension);
            Files.copy(content, destination, StandardCopyOption.REPLACE_EXISTING);
            return uploadsDirectory.relativize(destination).toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public StoredFeedbackImage storeFeedbackImage(UUID submissionId, MultipartFile file) {
        return storeFeedbackImage(submissionId, readContent(file), declaredContentType(file));
    }

    public StoredFeedbackImage storeFeedbackImage(UUID submissionId, byte[] content, String declaredContentType) {
        String extension = realImageExtensionOf(content, declaredContentType);
        Path directory = uploadsDirectory.resolve("feedback").resolve(submissionId.toString());
        try {
            Files.createDirectories(directory);
            Path destination = directory.resolve(UUID.randomUUID() + "." + extension);
            Files.write(destination, content);
            return new StoredFeedbackImage(uploadsDirectory.relativize(destination).toString(), "jpg".equals(extension) ? "image/jpeg" : "image/png",
                    content.length, sha256Of(content));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] readContent(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String realImageExtensionOf(byte[] content, String declaredContentType) {
        for (String extension : new String[]{"jpg", "png"}) {
            if (hasSignature(extension, content)) {
                return extension;
            }
        }
        throw new UnsupportedFileTypeException(declaredContentType);
    }

    private static boolean hasSignature(String extension, byte[] content) {
        try {
            return UploadedFileSignature.matches(extension, new ByteArrayInputStream(content));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String sha256Of(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void requireDecodableAvatarImage(String extension, MultipartFile file) {
        if (!isDecodableImage(extension, file, AVATAR_MIN_SIDE_PIXELS, AVATAR_MIN_SIDE_PIXELS)) {
            throw new InvalidImageException();
        }
    }

    private static boolean isDecodableImage(String extension, MultipartFile file, int minWidth, int minHeight) {
        String expectedFormat = "jpg".equals(extension) ? "jpeg" : extension;
        try (InputStream content = file.getInputStream(); ImageInputStream stream = ImageIO.createImageInputStream(content)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) {
                return false;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                if (!expectedFormat.equalsIgnoreCase(reader.getFormatName())) {
                    return false;
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < minWidth || height < minHeight || width > IMAGE_MAX_SIDE_PIXELS || height > IMAGE_MAX_SIDE_PIXELS) {
                    return false;
                }
                return reader.read(0) != null;
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    private static void requireSignatureOf(String extension, MultipartFile file) {
        try (InputStream content = file.getInputStream()) {
            if (!UploadedFileSignature.matches(extension, content)) {
                throw new UnsupportedFileTypeException(declaredContentType(file));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String declaredContentType(MultipartFile file) {
        String contentType = file.getContentType();
        return contentType == null ? "" : contentType;
    }

    public boolean exists(String relativePath) {
        return Files.isRegularFile(uploadsDirectory.resolve(relativePath));
    }

    public byte[] readBytes(String relativePath) {
        try {
            return Files.readAllBytes(uploadsDirectory.resolve(relativePath));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String storeQr(MultipartFile file) {
        String extension = switch (declaredContentType(file)) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            default -> throw new UnsupportedFileTypeException(declaredContentType(file));
        };
        requireSignatureOf(extension, file);
        Path dir = uploadsDirectory.resolve("payment-gateway");
        try {
            Files.createDirectories(dir);
            Path dest = dir.resolve("qr_" + UUID.randomUUID() + "." + extension);
            file.transferTo(dest);
            return uploadsDirectory.relativize(dest).toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void delete(String relativePath) {
        try {
            Files.deleteIfExists(uploadsDirectory.resolve(relativePath));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
