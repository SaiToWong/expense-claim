package com.ac002.expense.service;

import com.ac002.expense.entity.ClaimAnalysisRunEntity;
import com.ac002.expense.entity.ClaimAttachmentEntity;
import com.ac002.expense.entity.ClaimFieldSuggestionEntity;
import com.ac002.expense.repo.ClaimAnalysisRunRepository;
import com.ac002.expense.repo.ClaimAttachmentRepository;
import com.ac002.expense.repo.ClaimFieldSuggestionRepository;
import com.ac002.expense.util.Jsons;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DocumentAnalysisServiceImpl implements DocumentAnalysisService {
    private static final Pattern EMAIL = Pattern.compile("\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAYEE = Pattern.compile("(?im)\\b(?:payee|beneficiary|vendor|supplier)\\b\\s*[:：]\\s*([^\\n\\r]{2,150})");
    private static final Pattern INVOICE_NO = Pattern.compile("(?im)\\b(?:invoice\\s*(?:no|number)?|inv\\s*no|reference\\s*no|ref\\s*no)\\b\\s*[:：#-]?\\s*([A-Z0-9\\-/]{3,80})");
    private static final Pattern CURRENCY = Pattern.compile("\\b(HKD|USD|CNY|RMB|EUR|SGD|JPY|GBP)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern AMOUNT = Pattern.compile("(?im)\\b(?:total\\s*amount|claim\\s*amount|invoice\\s*amount|amount)\\b\\s*[:：]?\\s*([A-Z]{3})?\\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\\.\\d{1,2})|[0-9]+(?:\\.\\d{1,2}))");

    private final ClaimAttachmentRepository attachmentRepository;
    private final ClaimAnalysisRunRepository runRepository;
    private final ClaimFieldSuggestionRepository suggestionRepository;
    private final ObjectStorageService objectStorageService;
    private final PdfTextExtractor pdfTextExtractor;
    private final ImageOcrExtractor imageOcrExtractor;
    private final Jsons jsons;

    public DocumentAnalysisServiceImpl(ClaimAttachmentRepository attachmentRepository,
                                       ClaimAnalysisRunRepository runRepository,
                                       ClaimFieldSuggestionRepository suggestionRepository,
                                       ObjectStorageService objectStorageService,
                                       PdfTextExtractor pdfTextExtractor,
                                       ImageOcrExtractor imageOcrExtractor,
                                       Jsons jsons) {
        this.attachmentRepository = attachmentRepository;
        this.runRepository = runRepository;
        this.suggestionRepository = suggestionRepository;
        this.objectStorageService = objectStorageService;
        this.pdfTextExtractor = pdfTextExtractor;
        this.imageOcrExtractor = imageOcrExtractor;
        this.jsons = jsons;
    }

    @Override
    @Transactional
    public Map<String, Object> analyze(Long claimId, Collection<Long> attachmentIds, String actor) {
        List<ClaimAttachmentEntity> attachments = attachmentRepository.findAllByClaimIdAndIdInAndDeletedFlagFalse(claimId, attachmentIds);
        if (attachments.isEmpty()) throw new IllegalArgumentException("No attachments found for analysis");

        Map<String, Candidate> best = new LinkedHashMap<>();
        List<Map<String, Object>> issues = new ArrayList<>();

        for (ClaimAttachmentEntity attachment : attachments) {
            byte[] bytes = objectStorageService.read(attachment.getStorageKey());
            if (bytes == null || bytes.length == 0) {
                issues.add(Map.of(
                        "attachmentId", attachment.getId(),
                        "fileName", attachment.getOriginalFileName(),
                        "message", "Attachment file is empty or missing from storage"));
                continue;
            }
            ParseResult parsed = parseAttachment(attachment, bytes);
            attachmentRepository.save(attachment);
            applyMatches(best, parsed, attachment.getId());
            if (parsed.text().isBlank()) {
                issues.add(Map.of(
                        "attachmentId", attachment.getId(),
                        "fileName", attachment.getOriginalFileName(),
                        "message", parsed.usedOcr() ? "OCR produced no extractable text" : "No extractable text"));
            }
        }

        ClaimAnalysisRunEntity run = new ClaimAnalysisRunEntity();
        run.setClaimId(claimId);
        run.setAnalysisType("DOCUMENT_ANALYSIS");
        run.setTriggeredBy(actor == null || actor.isBlank() ? "system" : actor);
        run.setTriggeredAt(OffsetDateTime.now());
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("claimId", claimId);
        raw.put("issues", issues);
        raw.put("suggestionCount", best.size());
        raw.put("requiresManualReview", !issues.isEmpty());
        run.setRawResultJson(jsons.write(raw));
        runRepository.save(run);

        for (Candidate candidate : best.values()) {
            ClaimFieldSuggestionEntity entity = new ClaimFieldSuggestionEntity();
            entity.setClaimId(claimId);
            entity.setAnalysisRunId(run.getId());
            entity.setFieldKey(candidate.fieldKey);
            entity.setSuggestedValueJson(jsons.write(candidate.value));
            entity.setSourceSnippet(candidate.sourceSnippet);
            entity.setConfidence(candidate.confidence);
            entity.setSourceAttachmentId(candidate.attachmentId);
            entity.setSourcePage(1);
            entity.setCreatedBy(run.getTriggeredBy());
            entity.setCreatedAt(OffsetDateTime.now());
            suggestionRepository.save(entity);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("analysisRunId", run.getId());
        result.put("claimId", claimId);
        result.put("suggestionCount", best.size());
        result.put("requiresManualReview", !issues.isEmpty());
        result.put("issues", issues);
        return result;
    }

    private ParseResult parseAttachment(ClaimAttachmentEntity attachment, byte[] bytes) {
        String fileName = attachment.getOriginalFileName() == null ? "file" : attachment.getOriginalFileName();
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".pdf")) {
            PdfTextExtractor.Result result = pdfTextExtractor.extract(bytes, fileName);
            attachment.setPageCount(result.pageCount());
            return new ParseResult(result.text(), result.usedOcr());
        }
        if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp") || lower.endsWith(".bmp") || lower.endsWith(".tif") || lower.endsWith(".tiff")) {
            attachment.setPageCount(1);
            return new ParseResult(imageOcrExtractor.extract(bytes, fileName), true);
        }
        if (lower.endsWith(".txt") || lower.endsWith(".csv") || lower.endsWith(".json") || lower.endsWith(".xml") || lower.endsWith(".html") || lower.endsWith(".htm")) {
            attachment.setPageCount(1);
            return new ParseResult(new String(bytes, StandardCharsets.UTF_8), false);
        }
        return new ParseResult(new String(bytes, StandardCharsets.UTF_8), false);
    }

    private void applyMatches(Map<String, Candidate> best, ParseResult parsed, Long attachmentId) {
        String text = parsed.text() == null ? "" : parsed.text();
        match(best, "payeeName", PAYEE, text, attachmentId, 0.92, m -> cleanup(m.group(1)));
        match(best, "invoiceNo", INVOICE_NO, text, attachmentId, 0.9, m -> cleanup(m.group(1)));
        match(best, "applicantEmail", EMAIL, text, attachmentId, 0.96, m -> cleanupEmail(m.group()));
        match(best, "currency", CURRENCY, text, attachmentId, 0.84, m -> {
            String c = cleanup(m.group(1)).toUpperCase(Locale.ROOT);
            return c.equals("RMB") ? "CNY" : c;
        });
        Matcher amount = AMOUNT.matcher(text);
        if (amount.find()) {
            upsert(best, new Candidate("amount", amount.group(2).replace(",", ""), cleanup(amount.group()), BigDecimal.valueOf(0.88), attachmentId));
            if (amount.group(1) != null && !amount.group(1).isBlank()) {
                String curr = amount.group(1).toUpperCase(Locale.ROOT);
                upsert(best, new Candidate("currency", curr.equals("RMB") ? "CNY" : curr, cleanup(amount.group()), BigDecimal.valueOf(0.91), attachmentId));
            }
        }
    }

    private interface ValueFn { Object map(Matcher matcher); }

    private void match(Map<String, Candidate> best, String fieldKey, Pattern pattern, String text, Long attachmentId, double confidence, ValueFn fn) {
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            upsert(best, new Candidate(fieldKey, fn.map(matcher), cleanup(matcher.group()), BigDecimal.valueOf(confidence), attachmentId));
        }
    }

    private void upsert(Map<String, Candidate> best, Candidate candidate) {
        Candidate existing = best.get(candidate.fieldKey);
        if (existing == null || candidate.confidence.compareTo(existing.confidence) > 0) {
            best.put(candidate.fieldKey, candidate);
        }
    }

    private String cleanup(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").trim();
    }
    private String cleanupEmail(String value) {
        return cleanup(value).toLowerCase(Locale.ROOT).replace("@gmaill.com", "@gmail.com");
    }

    private record ParseResult(String text, boolean usedOcr) {}
    private static final class Candidate {
        private final String fieldKey; private final Object value; private final String sourceSnippet; private final BigDecimal confidence; private final Long attachmentId;
        private Candidate(String fieldKey, Object value, String sourceSnippet, BigDecimal confidence, Long attachmentId) { this.fieldKey = fieldKey; this.value = value; this.sourceSnippet = sourceSnippet; this.confidence = confidence; this.attachmentId = attachmentId; }
    }
}
