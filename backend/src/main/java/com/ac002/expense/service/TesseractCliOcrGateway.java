package com.ac002.expense.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class TesseractCliOcrGateway implements OcrGateway {
    private final String command;
    private final String language;
    private final int timeoutSeconds;

    public TesseractCliOcrGateway(
            @Value("${app.ocr.tesseract.command:tesseract}") String command,
            @Value("${app.ocr.tesseract.language:eng}") String language,
            @Value("${app.ocr.tesseract.timeout-seconds:60}") int timeoutSeconds) {
        this.command = command;
        this.language = language;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public String extractTextFromImage(byte[] imageBytes, String fileNameHint) {
        try {
            String suffix = fileNameHint != null && fileNameHint.contains(".") ? fileNameHint.substring(fileNameHint.lastIndexOf('.')) : ".png";
            Path input = Files.createTempFile("ocr-input-", suffix);
            Path outputBase = Files.createTempFile("ocr-output-", "");
            Files.write(input, imageBytes);

            List<String> cmd = new ArrayList<>();
            cmd.add(command);
            cmd.add(input.toString());
            cmd.add(outputBase.toString());
            cmd.add("-l");
            cmd.add(language);
            cmd.add("--psm");
            cmd.add("6");

            Process process = new ProcessBuilder(cmd).start();
            StreamCollector stderr = new StreamCollector(process.getErrorStream());
            stderr.start();
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException("Tesseract timeout");
            }
            stderr.join();
            if (process.exitValue() != 0) {
                throw new IllegalStateException("Tesseract failed: " + stderr.content());
            }
            Path txt = Path.of(outputBase + ".txt");
            String text = Files.exists(txt) ? Files.readString(txt, StandardCharsets.UTF_8) : "";
            Files.deleteIfExists(input);
            Files.deleteIfExists(txt);
            Files.deleteIfExists(outputBase);
            return text == null ? "" : text.trim();
        } catch (Exception e) {
            return "";
        }
    }

    private static final class StreamCollector extends Thread {
        private final InputStream inputStream;
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        private StreamCollector(InputStream inputStream) { this.inputStream = inputStream; }
        @Override public void run() {
            try (InputStream in = inputStream) {
                byte[] chunk = new byte[1024];
                int read;
                while ((read = in.read(chunk)) != -1) { buffer.write(chunk, 0, read); }
            } catch (IOException ignored) {}
        }
        private String content() { return buffer.toString(StandardCharsets.UTF_8); }
    }
}
