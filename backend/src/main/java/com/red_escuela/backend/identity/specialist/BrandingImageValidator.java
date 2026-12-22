package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.domain.BrandingKind;
import com.red_escuela.backend.identity.exception.InvalidBrandingImageException;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.regex.Pattern;

@Component
public class BrandingImageValidator {

    public static final int MAX_BYTES = 1_048_576;
    static final int LOGO_MIN_HEIGHT = 120;
    static final int ICON_MIN_SIDE = 512;
    static final int ICON_MAX_SIDE = 1024;

    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    private static final Pattern UNSAFE_SVG = Pattern.compile(
            "<script|<foreignObject|<iframe|<embed|<object|javascript:|\\son[a-z]+\\s*=|(?:href|src)\\s*=\\s*[\"']\\s*(?:https?:|//|data:text)",
            Pattern.CASE_INSENSITIVE);

    public String validate(BrandingKind kind, byte[] content) {
        if (content == null || content.length == 0) {
            throw new InvalidBrandingImageException("El archivo está vacío.");
        }
        if (content.length > MAX_BYTES) {
            throw new InvalidBrandingImageException("El archivo pesa más de 1 MB.");
        }
        if (kind == BrandingKind.ICON) {
            requirePng(content);
            requireIconDimensions(readImage(content));
            return "image/png";
        }
        if (isPng(content)) {
            requireLogoHeight(readImage(content));
            return "image/png";
        }
        if (isWebp(content)) {
            return "image/webp";
        }
        if (isSvg(content)) {
            return "image/svg+xml";
        }
        throw new InvalidBrandingImageException("El logo tiene que ser SVG, PNG o WebP.");
    }

    private static boolean isPng(byte[] content) {
        return content.length > PNG_SIGNATURE.length && Arrays.equals(Arrays.copyOf(content, PNG_SIGNATURE.length), PNG_SIGNATURE);
    }

    private static boolean isWebp(byte[] content) {
        return content.length > 12
                && new String(content, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                && new String(content, 8, 4, StandardCharsets.US_ASCII).equals("WEBP");
    }

    private static boolean isSvg(byte[] content) {
        String text = new String(content, StandardCharsets.UTF_8);
        if (!text.contains("<svg")) {
            return false;
        }
        if (UNSAFE_SVG.matcher(text).find()) {
            throw new InvalidBrandingImageException("El SVG tiene contenido no permitido (scripts o vínculos externos).");
        }
        return true;
    }

    private static void requirePng(byte[] content) {
        if (!isPng(content)) {
            throw new InvalidBrandingImageException("El ícono tiene que ser un PNG.");
        }
    }

    private static BufferedImage readImage(byte[] content) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(content));
            if (image == null) {
                throw new InvalidBrandingImageException("No pudimos leer la imagen.");
            }
            return image;
        } catch (IOException failure) {
            throw new InvalidBrandingImageException("No pudimos leer la imagen.");
        }
    }

    private static void requireLogoHeight(BufferedImage image) {
        if (image.getHeight() < LOGO_MIN_HEIGHT) {
            throw new InvalidBrandingImageException("El logo tiene que medir al menos " + LOGO_MIN_HEIGHT + " px de alto.");
        }
    }

    private static void requireIconDimensions(BufferedImage image) {
        if (image.getWidth() != image.getHeight()) {
            throw new InvalidBrandingImageException("El ícono tiene que ser cuadrado.");
        }
        if (image.getWidth() < ICON_MIN_SIDE || image.getWidth() > ICON_MAX_SIDE) {
            throw new InvalidBrandingImageException("El ícono tiene que medir entre " + ICON_MIN_SIDE + " y " + ICON_MAX_SIDE + " px de lado.");
        }
    }
}
