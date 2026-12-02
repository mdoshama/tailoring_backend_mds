package com.mdsbespoke.tailor.media;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

/**
 * Validates an uploaded picture and re-encodes it. The original bytes are never stored or served:
 * decoding and re-encoding drops EXIF/GPS data and anything hidden inside the file.
 */
final class ImageProcessor {

    static final int MAX_SIDE = 2000;
    static final int THUMB_SIDE = 480;
    static final int MIN_SIDE = 200;
    /** Rejects "decompression bombs": small files that expand to enormous bitmaps. */
    private static final long MAX_PIXELS = 36_000_000L;
    private static final float JPEG_QUALITY = 0.86f;

    record Result(byte[] full, byte[] thumb, int width, int height) {
    }

    private ImageProcessor() {
    }

    static Result process(byte[] bytes) {
        if (!hasImageSignature(bytes)) {
            throw new InvalidImageException("Only JPEG or PNG pictures are accepted.");
        }
        BufferedImage source = decode(bytes);
        BufferedImage rgb = toRgb(source);
        BufferedImage full = fit(rgb, MAX_SIDE);
        BufferedImage thumb = fit(rgb, THUMB_SIDE);
        try {
            return new Result(encodeJpeg(full), encodeJpeg(thumb), full.getWidth(), full.getHeight());
        } catch (IOException e) {
            throw new InvalidImageException("The picture could not be processed.");
        }
    }

    /** JPEG starts FF D8 FF; PNG starts with its 8-byte signature. The declared type is never trusted. */
    static boolean hasImageSignature(byte[] b) {
        boolean jpeg = b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
        boolean png = b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
        return jpeg || png;
    }

    private static BufferedImage decode(byte[] bytes) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                throw new InvalidImageException("The file is not a readable picture.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int w = reader.getWidth(0);
                int h = reader.getHeight(0);
                if (w < MIN_SIDE || h < MIN_SIDE) {
                    throw new InvalidImageException("The picture is too small. Use at least 200 x 200 pixels.");
                }
                if ((long) w * h > MAX_PIXELS) {
                    throw new InvalidImageException("The picture is too large. Use at most 36 megapixels.");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof InvalidImageException invalid) {
                throw invalid;
            }
            // Typical cause: a CMYK JPEG, which Java cannot decode.
            throw new InvalidImageException("The picture could not be read. Save it as a standard RGB JPEG or PNG.");
        }
    }

    private static BufferedImage toRgb(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, out.getWidth(), out.getHeight());
            g.drawImage(src, 0, 0, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    /** Scales down so the longest side is at most {@code maxSide}; never enlarges. */
    private static BufferedImage fit(BufferedImage src, int maxSide) {
        int longest = Math.max(src.getWidth(), src.getHeight());
        if (longest <= maxSide) {
            return src;
        }
        double scale = (double) maxSide / longest;
        int targetW = Math.max(1, (int) Math.round(src.getWidth() * scale));
        int targetH = Math.max(1, (int) Math.round(src.getHeight() * scale));
        BufferedImage current = src;
        // Halve repeatedly for a clean result on large reductions, then do the final step.
        while (current.getWidth() / 2 > targetW && current.getHeight() / 2 > targetH) {
            current = resize(current, current.getWidth() / 2, current.getHeight() / 2);
        }
        return resize(current, targetW, targetH);
    }

    private static BufferedImage resize(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    private static byte[] encodeJpeg(BufferedImage image) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
             MemoryCacheImageOutputStream out = new MemoryCacheImageOutputStream(bytes)) {
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(JPEG_QUALITY);
            writer.setOutput(out);
            writer.write(null, new IIOImage(image, null, null), param);
            out.flush();
            return bytes.toByteArray();
        } finally {
            writer.dispose();
        }
    }
}
