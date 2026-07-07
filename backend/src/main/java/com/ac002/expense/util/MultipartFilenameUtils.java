package com.ac002.expense.util;

import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public final class MultipartFilenameUtils {
    private MultipartFilenameUtils() {}

    public static String decodeOriginalFilename(MultipartFile file) {
        if (file == null) {
            return "upload.bin";
        }
        return decodeOriginalFilename(file.getOriginalFilename());
    }

    public static String decodeOriginalFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            return "upload.bin";
        }
        String normalized = rawFilename.replace("\\", "/");
        normalized = normalized.substring(normalized.lastIndexOf('/') + 1).trim();
        if (normalized.isBlank()) {
            return "upload.bin";
        }
        return recoverUtf8IfNeeded(normalized);
    }

    public static String sanitizeForStorage(String fileName) {
        String decoded = fileName == null || fileName.isBlank() ? "upload.bin" : fileName.trim();
        decoded = decoded.replace("\\", "/");
        decoded = decoded.substring(decoded.lastIndexOf('/') + 1);
        decoded = decoded.replace("..", "").replaceAll("[\\x00-\\x1f]", "");
        return decoded.isBlank() ? "upload.bin" : decoded;
    }

    private static String recoverUtf8IfNeeded(String filename) {
        if (!looksLikeMojibake(filename)) {
            return filename;
        }
        String recovered = new String(filename.getBytes(Charset.forName("ISO-8859-1")), StandardCharsets.UTF_8);
        if (!recovered.isBlank() && !recovered.contains("\uFFFD")) {
            return recovered;
        }
        return filename;
    }

    private static boolean looksLikeMojibake(String filename) {
        return filename.chars().anyMatch(ch -> ch == 0x00C3 || ch == 0x00C2 || ch == 0x00E2);
    }
}
