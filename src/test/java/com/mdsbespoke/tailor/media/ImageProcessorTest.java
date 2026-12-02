package com.mdsbespoke.tailor.media;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class ImageProcessorTest {

    private static byte[] image(int w, int h, String format) throws IOException {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                img.setRGB(x, y, ((x * 7) & 0xFF) << 16 | ((y * 3) & 0xFF) << 8 | 0x40);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, format, out);
        return out.toByteArray();
    }

    @Test
    void largePngIsReencodedAsBoundedJpeg() throws IOException {
        ImageProcessor.Result result = ImageProcessor.process(image(3000, 2000, "png"));
        assertEquals(ImageProcessor.MAX_SIDE, Math.max(result.width(), result.height()));
        BufferedImage full = ImageIO.read(new ByteArrayInputStream(result.full()));
        BufferedImage thumb = ImageIO.read(new ByteArrayInputStream(result.thumb()));
        assertEquals(result.width(), full.getWidth());
        assertEquals(ImageProcessor.THUMB_SIDE, Math.max(thumb.getWidth(), thumb.getHeight()));
        // Output is always a JPEG, whatever came in.
        assertTrue(ImageProcessor.hasImageSignature(result.full()));
        assertEquals((byte) 0xFF, result.full()[0]);
        assertEquals((byte) 0xD8, result.full()[1]);
    }

    @Test
    void smallPictureIsNotEnlarged() throws IOException {
        ImageProcessor.Result result = ImageProcessor.process(image(600, 400, "jpg"));
        assertEquals(600, result.width());
        assertEquals(400, result.height());
    }

    @Test
    void rejectsTooSmallPicture() throws IOException {
        assertThrows(InvalidImageException.class, () -> ImageProcessor.process(image(100, 100, "png")));
    }

    @Test
    void rejectsFilesThatOnlyClaimToBePictures() {
        byte[] script = "<script>alert(1)</script>".getBytes();
        assertFalse(ImageProcessor.hasImageSignature(script));
        assertThrows(InvalidImageException.class, () -> ImageProcessor.process(script));
    }

    @Test
    void rejectsTruncatedPicture() throws IOException {
        byte[] good = image(800, 800, "png");
        byte[] cut = java.util.Arrays.copyOf(good, 40);
        assertThrows(InvalidImageException.class, () -> ImageProcessor.process(cut));
    }
}
