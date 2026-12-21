package com.red_escuela.backend.shared.storage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;

public final class TestImages {
    private TestImages() {
    }

    public static byte[] png(int width, int height) {
        return encode("png", BufferedImage.TYPE_BYTE_BINARY, width, height);
    }

    public static byte[] jpeg(int width, int height) {
        return encode("jpg", BufferedImage.TYPE_INT_RGB, width, height);
    }

    public static byte[] pngPaddedTo(int width, int height, int totalBytes) {
        byte[] image = png(width, height);
        byte[] padded = Arrays.copyOf(image, totalBytes);
        Arrays.fill(padded, image.length, totalBytes, (byte) 'a');
        return padded;
    }

    private static byte[] encode(String format, int type, int width, int height) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            ImageIO.write(new BufferedImage(width, height, type), format, out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }
}
