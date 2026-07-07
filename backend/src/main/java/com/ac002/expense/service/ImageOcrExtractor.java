package com.ac002.expense.service;

import org.springframework.stereotype.Service;

@Service
public class ImageOcrExtractor {
    private final OcrGateway ocrGateway;

    public ImageOcrExtractor(OcrGateway ocrGateway) {
        this.ocrGateway = ocrGateway;
    }

    public String extract(byte[] imageBytes, String fileName) {
        return ocrGateway.extractTextFromImage(imageBytes, fileName);
    }
}
