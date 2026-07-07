package com.ac002.expense.service;

public interface OcrGateway {
    String extractTextFromImage(byte[] imageBytes, String fileNameHint);
}
