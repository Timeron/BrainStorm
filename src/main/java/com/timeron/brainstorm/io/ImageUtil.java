package com.timeron.brainstorm.io;

import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Reading, high-quality down-scaling and PNG encoding of imported pictures. */
public final class ImageUtil {
    private ImageUtil() {
    }

    /** Reads any supported image and returns PNG bytes scaled so that the longest side is at most {@code maxSide}. */
    public static byte[] loadScaledPng(File file, int maxSide) throws IOException {
        BufferedImage src = null;
        try {
            src = ImageIO.read(file);
        } catch (Exception ignored) {
            // e.g. CMYK JPEG – try JavaFX's decoder below
        }
        if (src == null) src = readWithJavaFx(file);
        if (src == null) throw new IOException("unsupported or damaged image format");
        return toPng(scaleToFit(src, maxSide));
    }

    /** Same as {@link #loadScaledPng(File, int)} for picture bytes (e.g. read from a zip entry). */
    public static byte[] scaledPng(byte[] data, int maxSide) throws IOException {
        BufferedImage src = null;
        try {
            src = ImageIO.read(new java.io.ByteArrayInputStream(data));
        } catch (Exception ignored) {
            // fall back to JavaFX
        }
        if (src == null) {
            Image img = new Image(new java.io.ByteArrayInputStream(data));
            if (!img.isError() && img.getWidth() > 0) src = fromFx(img);
        }
        if (src == null) throw new IOException("unsupported image format");
        return toPng(scaleToFit(src, maxSide));
    }

    /** Down-scales (never up-scales) keeping the aspect ratio, halving step by step for a smooth result. */
    public static BufferedImage scaleToFit(BufferedImage src, int maxSide) {
        int w = src.getWidth(), h = src.getHeight();
        double k = Math.min(1.0, (double) maxSide / Math.max(w, h));
        int tw = Math.max(1, (int) Math.round(w * k));
        int th = Math.max(1, (int) Math.round(h * k));

        BufferedImage cur = resize(src, w, h, RenderingHints.VALUE_INTERPOLATION_BILINEAR); // normalise to ARGB
        int cw = w, ch = h;
        while (cw / 2 >= tw && ch / 2 >= th) {
            cw /= 2;
            ch /= 2;
            cur = resize(cur, cw, ch, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        }
        if (cw != tw || ch != th) cur = resize(cur, tw, th, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        return cur;
    }

    private static BufferedImage resize(BufferedImage img, int w, int h, Object interpolation) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interpolation);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(img, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    public static byte[] toPng(BufferedImage img) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    private static BufferedImage readWithJavaFx(File file) {
        Image img = new Image(file.toURI().toString());
        if (img.isError() || img.getWidth() <= 0) return null;
        return fromFx(img);
    }

    public static BufferedImage fromFx(Image img) {
        int w = (int) img.getWidth(), h = (int) img.getHeight();
        PixelReader reader = img.getPixelReader();
        if (reader == null) return null;
        int[] argb = new int[w * h];
        reader.getPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), argb, 0, w);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, w, h, argb, 0, w);
        return out;
    }

    /** Stable id for picture content, used to de-duplicate the library. */
    public static String hash(byte[] data) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(data);
            return HexFormat.of().formatHex(d).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(new String(data, StandardCharsets.ISO_8859_1).hashCode());
        }
    }
}
