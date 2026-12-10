package com.kqm.publishing.module.content;

import com.kqm.publishing.module.content.adapter.PdfLogoWatermarkService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class PdfLogoWatermarkServiceTest {

    @Test
    void appliesBackgroundLogoToEveryPdfPageWithoutObscuringText() throws Exception {
        ByteArrayOutputStream rawOut = new ByteArrayOutputStream();
        try (PDDocument sample = new PDDocument()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            for (int i = 1; i <= 2; i++) {
                PDPage page = new PDPage();
                sample.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(sample, page)) {
                    cs.beginText();
                    cs.setFont(font, 14);
                    cs.newLineAtOffset(72, 700);
                    cs.showText("Chapter " + i + ": General Pathology Principles");
                    cs.endText();
                }
            }
            sample.save(rawOut);
        }

        PdfLogoWatermarkService service = new PdfLogoWatermarkService();
        PdfLogoWatermarkService.WatermarkedPdfResult res = service.applyAndInspect(rawOut.toByteArray());

        assertTrue(res.watermarkApplied());
        assertEquals(2, res.pageCount());
        assertTrue(res.bytes().length > rawOut.size());

        try (PDDocument verified = Loader.loadPDF(res.bytes())) {
            assertEquals(2, verified.getNumberOfPages());
            for (PDPage page : verified.getPages()) {
                boolean hasImageResource = false;
                for (COSName name : page.getResources().getXObjectNames()) {
                    if (page.getResources().isImageXObject(name)) {
                        hasImageResource = true;
                        break;
                    }
                }
                assertTrue(hasImageResource, "Expected embedded KQM logo XObject on every page");
            }
            String extracted = new PDFTextStripper().getText(verified);
            assertTrue(extracted.contains("Chapter 1: General Pathology Principles"));
            assertTrue(extracted.contains("Chapter 2: General Pathology Principles"));
        }
    }
}
