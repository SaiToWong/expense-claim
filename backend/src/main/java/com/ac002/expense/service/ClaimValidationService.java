package com.ac002.expense.service;

import com.ac002.expense.dto.ValidationSummary;
import com.ac002.expense.util.DraftFieldReader;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class ClaimValidationService {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    public ValidationSummary validateDraft(Map<String, Object> draft) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        if (draft == null || draft.isEmpty()) {
            errors.add("draft payload is required");
            return new ValidationSummary(true, errors, warnings);
        }

        required(draft, errors, "applicantName");
        String email = DraftFieldReader.firstString(draft, "applicantEmail", "email");
        if (email.isBlank()) {
            errors.add("applicantEmail/email is required");
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            errors.add("Applicant email format is invalid");
        }
        required(draft, errors, "payeeName");

        String currency = DraftFieldReader.firstString(draft, "currency", "paymentCurrency");
        if (currency.isBlank()) errors.add("currency/paymentCurrency is required");

        BigDecimal amount = DraftFieldReader.toDecimal(
                DraftFieldReader.firstValue(draft, "amount", "totalAmount", "claimAmount"));
        if (amount == null) {
            errors.add("amount/totalAmount/claimAmount must be a valid number");
        } else if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("Claim amount must be greater than 0");
        }

        String purpose = DraftFieldReader.firstString(draft, "purpose", "description");
        if (purpose.isBlank()) errors.add("purpose/description is required");

        if (DraftFieldReader.firstString(draft, "invoiceNo").isBlank()) {
            warnings.add("Invoice No is blank");
        }
        String payeeName = DraftFieldReader.firstString(draft, "payeeName");
        String applicantName = DraftFieldReader.firstString(draft, "applicantName");
        if (!payeeName.isBlank() && payeeName.equalsIgnoreCase(applicantName)) {
            warnings.add("Payee Name matches Applicant Name, please verify");
        }
        return new ValidationSummary(!errors.isEmpty(), errors, warnings);
    }

    public ValidationSummary validateVoucher(Map<String, Object> approvedSnapshot, Map<String, Object> voucher) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        if (voucher == null || voucher.isEmpty()) {
            errors.add("voucher payload is required");
            return new ValidationSummary(true, errors, warnings);
        }

        Map<String, Object> header = voucher.get("header") instanceof Map<?, ?> map
                ? (Map<String, Object>) map : Map.of();
        List<Map<String, Object>> lines = voucher.get("lines") instanceof List<?> lineList
                ? lineList.stream().filter(Map.class::isInstance).map(Map.class::cast)
                        .map(v -> (Map<String, Object>) v).toList()
                : List.of();

        required(header, errors, "voucherNo");
        required(header, errors, "postingDate");
        required(header, errors, "companyCode");
        required(header, errors, "currency");

        if (lines.isEmpty()) {
            errors.add("At least one voucher line is required");
        }

        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < lines.size(); i++) {
            Map<String, Object> line = lines.get(i);
            String prefix = "Line " + (i + 1) + ": ";
            if (DraftFieldReader.trimString(line.get("accountCode")).isBlank()) {
                errors.add(prefix + "accountCode is required");
            }
            if (DraftFieldReader.trimString(line.get("description")).isBlank()) {
                errors.add(prefix + "description is required");
            }
            BigDecimal lineAmount = DraftFieldReader.toDecimal(line.get("amount"));
            if (lineAmount == null) {
                errors.add(prefix + "amount must be a valid number");
            } else if (lineAmount.compareTo(BigDecimal.ZERO) <= 0) {
                errors.add(prefix + "amount must be greater than 0");
            } else {
                total = total.add(lineAmount);
            }
        }

        BigDecimal approvedAmount = DraftFieldReader.toDecimal(
                DraftFieldReader.firstValue(approvedSnapshot, "amount", "totalAmount", "claimAmount"));
        if (approvedAmount != null && total.compareTo(BigDecimal.ZERO) > 0 && total.compareTo(approvedAmount) != 0) {
            errors.add("Voucher line total must equal approved claim amount");
        }
        if (DraftFieldReader.trimString(header.get("reference")).isBlank()) {
            warnings.add("Voucher reference is blank");
        }
        return new ValidationSummary(!errors.isEmpty(), errors, warnings);
    }

    private void required(Map<String, Object> map, List<String> errors, String key) {
        if (DraftFieldReader.trimString(map.get(key)).isBlank()) {
            errors.add(key + " is required");
        }
    }
}
