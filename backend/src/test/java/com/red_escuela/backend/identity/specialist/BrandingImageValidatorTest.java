package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.domain.BrandingKind;
import com.red_escuela.backend.identity.exception.InvalidBrandingImageException;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BrandingImageValidatorTest {

    private final BrandingImageValidator validator = new BrandingImageValidator();

    @Test
    void aSquareIconInRangeIsAccepted() throws IOException {
        assertThat(validator.validate(BrandingKind.ICON, png(512, 512))).isEqualTo("image/png");
    }

    @Test
    void anIconThatIsNotSquareOrIsTooSmallIsRejected() throws IOException {
        assertThatThrownBy(() -> validator.validate(BrandingKind.ICON, png(600, 512))).isInstanceOf(InvalidBrandingImageException.class).hasMessageContaining("cuadrado");
        assertThatThrownBy(() -> validator.validate(BrandingKind.ICON, png(256, 256))).isInstanceOf(InvalidBrandingImageException.class).hasMessageContaining("entre 512 y 1024");
    }

    @Test
    void anIconThatIsNotAPngIsRejected() {
        assertThatThrownBy(() -> validator.validate(BrandingKind.ICON, "<svg></svg>".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(InvalidBrandingImageException.class).hasMessageContaining("PNG");
    }

    @Test
    void aWideLogoOfEnoughHeightIsAcceptedAndAShortOneIsRejected() throws IOException {
        assertThat(validator.validate(BrandingKind.LIGHT, png(600, 120))).isEqualTo("image/png");
        assertThatThrownBy(() -> validator.validate(BrandingKind.DARK, png(600, 100))).isInstanceOf(InvalidBrandingImageException.class).hasMessageContaining("120");
    }

    @Test
    void aCleanSvgIsAcceptedAndOneWithScriptsOrExternalLinksIsRejected() {
        assertThat(validator.validate(BrandingKind.LIGHT, "<svg xmlns=\"http://www.w3.org/2000/svg\"><rect/></svg>".getBytes(StandardCharsets.UTF_8))).isEqualTo("image/svg+xml");
        assertThatThrownBy(() -> validator.validate(BrandingKind.LIGHT, "<svg><script>alert(1)</script></svg>".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(InvalidBrandingImageException.class);
        assertThatThrownBy(() -> validator.validate(BrandingKind.LIGHT, "<svg onload=\"x()\"></svg>".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(InvalidBrandingImageException.class);
        assertThatThrownBy(() -> validator.validate(BrandingKind.LIGHT, "<svg><image href=\"https://evil.example/x.png\"/></svg>".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(InvalidBrandingImageException.class);
    }

    @Test
    void emptyOversizedAndUnknownFilesAreRejected() {
        assertThatThrownBy(() -> validator.validate(BrandingKind.LIGHT, new byte[0])).isInstanceOf(InvalidBrandingImageException.class);
        assertThatThrownBy(() -> validator.validate(BrandingKind.LIGHT, new byte[BrandingImageValidator.MAX_BYTES + 1])).isInstanceOf(InvalidBrandingImageException.class);
        assertThatThrownBy(() -> validator.validate(BrandingKind.LIGHT, "no soy una imagen".getBytes(StandardCharsets.UTF_8))).isInstanceOf(InvalidBrandingImageException.class);
    }

    private static byte[] png(int width, int height) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", out);
        return out.toByteArray();
    }
}
