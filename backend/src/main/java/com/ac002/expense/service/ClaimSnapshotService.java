package com.ac002.expense.service;

import com.ac002.expense.dto.VoucherLineInput;
import com.ac002.expense.entity.ClaimEntity;
import com.ac002.expense.util.DraftFieldReader;
import com.ac002.expense.util.Jsons;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads and normalizes claim snapshot / voucher JSON payloads.
 */
@Service
public class ClaimSnapshotService {
    private final Jsons jsons;

    public ClaimSnapshotService(Jsons jsons) {
        this.jsons = jsons;
    }

    public Map<String, Object> readSnapshot(String primaryJson, String fallbackJson) {
        Map<String, Object> primary = jsons.readMap(primaryJson);
        if (primary != null && !primary.isEmpty()) {
            return primary;
        }
        Map<String, Object> fallback = jsons.readMap(fallbackJson);
        return fallback == null ? Map.of() : fallback;
    }

    public Map<String, Object> readVoucherOrDefault(ClaimEntity claim, Map<String, Object> approvedSnapshot) {
        Map<String, Object> voucher = jsons.readMap(claim.getVoucherJson());
        if (voucher != null && !voucher.isEmpty()) {
            return voucher;
        }
        Map<String, Object> snapshot = approvedSnapshot == null ? Map.of() : approvedSnapshot;

        Map<String, Object> header = new LinkedHashMap<>();
        header.put("voucherNo", "");
        header.put("postingDate", "");
        header.put("companyCode", "AC002");
        header.put("currency", DraftFieldReader.firstString(snapshot, "currency", "paymentCurrency"));
        header.put("reference", DraftFieldReader.firstString(snapshot, "invoiceNo"));

        List<Map<String, Object>> lines = new ArrayList<>();
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("accountCode", "");
        line.put("costCenter", "");
        line.put("taxCode", "");
        line.put("description", DraftFieldReader.firstString(snapshot, "purpose", "description"));
        line.put("amount", DraftFieldReader.firstValue(snapshot, "amount", "totalAmount", "claimAmount"));
        lines.add(line);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("header", header);
        result.put("lines", lines);
        return result;
    }

    public Map<String, Object> normalizeVoucher(
            com.ac002.expense.dto.SaveVoucherRequest request,
            Map<String, Object> approvedSnapshot) {
        Map<String, Object> snapshot = approvedSnapshot == null ? Map.of() : approvedSnapshot;

        Map<String, Object> header = new LinkedHashMap<>();
        if (request != null && request.header() != null) {
            header.putAll(request.header());
        }
        header.putIfAbsent("companyCode", "AC002");
        header.putIfAbsent("currency", DraftFieldReader.firstString(snapshot, "currency", "paymentCurrency"));
        header.putIfAbsent("reference", DraftFieldReader.firstString(snapshot, "invoiceNo"));

        List<Map<String, Object>> lines = new ArrayList<>();
        if (request != null && request.lines() != null) {
            for (VoucherLineInput input : request.lines()) {
                if (input == null) continue;
                Map<String, Object> line = new LinkedHashMap<>();
                line.put("accountCode", DraftFieldReader.trimString(input.accountCode()));
                line.put("costCenter", DraftFieldReader.trimString(input.costCenter()));
                line.put("taxCode", DraftFieldReader.trimString(input.taxCode()));
                line.put("description", DraftFieldReader.trimString(input.description()));
                line.put("amount", input.amount());
                lines.add(line);
            }
        }

        Map<String, Object> voucher = new LinkedHashMap<>();
        voucher.put("header", header);
        voucher.put("lines", lines);
        return voucher;
    }
}
