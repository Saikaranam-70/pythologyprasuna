package com.kqm.publishing.module.content.adapter;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Stamps the official Knowledge of Quantum Medicine emblem softly into the background layer
 * (AppendMode.PREPEND + ~8.5% opacity) of every page of uploaded PDF books so typography,
 * tables, and figures remain sharp and readable on top.
 */
@Service
public class PdfLogoWatermarkService {
    private static final Logger log = LoggerFactory.getLogger(PdfLogoWatermarkService.class);
    private static final float WATERMARK_ALPHA = 0.085f;
    private static final float PAGE_WIDTH_FRACTION = 0.42f;

    public record WatermarkedPdfResult(byte[] bytes, int pageCount, boolean watermarkApplied) {}

    public byte[] applyBackgroundLogoWatermark(byte[] originalPdfBytes) {
        return applyAndInspect(originalPdfBytes).bytes();
    }

    public WatermarkedPdfResult applyAndInspect(byte[] originalPdfBytes) {
        if (originalPdfBytes == null || originalPdfBytes.length == 0) {
            return new WatermarkedPdfResult(originalPdfBytes, 0, false);
        }
        BufferedImage logoImage = loadCircularWatermarkLogo();
        if (logoImage == null) {
            log.warn("KQM watermark logo asset unavailable; skipping PDF background stamp.");
            return new WatermarkedPdfResult(originalPdfBytes, 0, false);
        }

        try (PDDocument doc = Loader.loadPDF(originalPdfBytes);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDImageXObject pdLogo = LosslessFactory.createFromImage(doc, logoImage);
            PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
            gs.setNonStrokingAlphaConstant(WATERMARK_ALPHA);
            gs.setAlphaSourceFlag(true);

            int pageCount = doc.getNumberOfPages();
            for (PDPage page : doc.getPages()) {
                PDRectangle box = page.getCropBox() != null ? page.getCropBox() : page.getMediaBox();
                if (box == null) continue;

                float targetSize = Math.min(box.getWidth(), box.getHeight()) * PAGE_WIDTH_FRACTION;
                float aspect = (float) logoImage.getHeight() / Math.max(1, logoImage.getWidth());
                float drawW = targetSize;
                float drawH = targetSize * aspect;
                float drawX = box.getLowerLeftX() + (box.getWidth() - drawW) / 2f;
                float drawY = box.getLowerLeftY() + (box.getHeight() - drawH) / 2f;

                try (PDPageContentStream cs = new PDPageContentStream(
                    doc,
                    page,
                    PDPageContentStream.AppendMode.PREPEND,
                    true,
                    true
                )) {
                    cs.saveGraphicsState();
                    cs.setGraphicsStateParameters(gs);
                    cs.drawImage(pdLogo, drawX, drawY, drawW, drawH);
                    cs.restoreGraphicsState();
                }
            }

            doc.save(out);
            return new WatermarkedPdfResult(out.toByteArray(), pageCount, true);
        } catch (Exception ex) {
            log.warn("Unable to watermark PDF pages cleanly ({}); preserving original file.", ex.getMessage());
            return new WatermarkedPdfResult(originalPdfBytes, 0, false);
        }
    }

    private BufferedImage loadCircularWatermarkLogo() {
        try {
            BufferedImage raw = null;
            ClassPathResource resource = new ClassPathResource("brand/kqm-logo.png");
            if (resource.exists()) {
                try (InputStream is = resource.getInputStream()) {
                    raw = ImageIO.read(is);
                }
            }
            if (raw == null) {
                Path fallback = Path.of("src", "main", "resources", "brand", "kqm-logo.png");
                if (Files.exists(fallback)) {
                    raw = ImageIO.read(fallback.toFile());
                }
            }
            if (raw == null) return null;

            int size = 360;
            BufferedImage clean = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = clean.createGraphics();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.setClip(new Ellipse2D.Float(4, 4, size - 8, size - 8));
                g.drawImage(raw, 0, 0, size, size, null);
            } finally {
                g.dispose();
            }

            // Strip outer solid near-white background pixels so only the emblem renders softly on white pages
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    int argb = clean.getRGB(x, y);
                    int a = (argb >>> 24) & 0xFF;
                    if (a == 0) continue;
                    Color c = new Color(argb, true);
                    if (c.getRed() > 240 && c.getGreen() > 240 && c.getBlue() > 240) {
                        clean.setRGB(x, y, 0x00FFFFFF);
                    }
                }
            }
            return clean;
        } catch (Exception ex) {
            log.warn("Error loading KQM watermark emblem: {}", ex.getMessage());
            return null;
        }
    }
}
