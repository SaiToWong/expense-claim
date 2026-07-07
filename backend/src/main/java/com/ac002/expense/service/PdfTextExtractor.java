package com.ac002.expense.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

@Service
public class PdfTextExtractor {
    private final OcrGateway ocrGateway;
    private final int dpi;
    private final int searchableMinChars;

    public PdfTextExtractor(OcrGateway ocrGateway,
                            @Value("${app.pdf.ocr.dpi:180}") int dpi,
                            @Value("${app.pdf.searchable-text-min-chars:40}") int searchableMinChars) {
        this.ocrGateway = ocrGateway;
        this.dpi = dpi;
        this.searchableMinChars = searchableMinChars;
    }

    public Result extract(byte[] pdfBytes, String fileName) {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String embedded = stripper.getText(document);
            if (embedded != null && embedded.trim().length() >= searchableMinChars) {
                return new Result(embedded.trim(), document.getNumberOfPages(), false);
            }
            PDFRenderer renderer = new PDFRenderer(document);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < document.getNumberOfPages(); i++) {
                BufferedImage image = renderer.renderImageWithDPI(i, dpi, ImageType.RGB);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                ImageIO.write(image, "png", out);
                String pageText = ocrGateway.extractTextFromImage(out.toByteArray(), fileName + "-page-" + (i + 1) + ".png");
                if (!pageText.isBlank()) {
                    sb.append(pageText).append("\n\n");
                }
            }
            return new Result(sb.toString().trim(), document.getNumberOfPages(), true);
        } catch (Exception e) {
            return new Result("", 0, false);
        }
    }

    public record Result(String text, int pageCount, boolean usedOcr) {}
}
