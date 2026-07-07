package com.ac002.expense.service;

import com.ac002.expense.dto.BootstrapClaimResponse;
import com.ac002.expense.dto.ValidationSummary;
import com.ac002.expense.entity.ClaimEntity;
import com.ac002.expense.entity.ClaimStatus;
import com.ac002.expense.repo.ClaimRepository;
import com.ac002.expense.util.Jsons;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BootstrapService {
    private final ClaimRepository claimRepository;
    private final Jsons jsons;
    private final ClaimValidationService claimValidationService;
    private final ClaimAuditService claimAuditService;
    private final ClaimAccessService claimAccess;

    public BootstrapService(ClaimRepository claimRepository, Jsons jsons, ClaimValidationService claimValidationService, ClaimAuditService claimAuditService, ClaimAccessService claimAccess) {
        this.claimRepository = claimRepository;
        this.jsons = jsons;
        this.claimValidationService = claimValidationService;
        this.claimAuditService = claimAuditService;
        this.claimAccess = claimAccess;
    }

    @Transactional
    public BootstrapClaimResponse ensureDemoClaim() {
        ClaimEntity claim = claimRepository.findByClaimNo("CLM-DEMO-1001").orElseGet(() -> {
            ClaimEntity created = new ClaimEntity();
            created.setClaimNo("CLM-DEMO-1001");
            created.setStatus(ClaimStatus.DRAFT);
            created.setVersion(1L);
            created.setDraftJson(jsons.write(defaultDraft()));
            created.setCreatedAt(OffsetDateTime.now());
            created.setUpdatedAt(OffsetDateTime.now());
            ClaimEntity saved = claimRepository.save(created);
            claimAuditService.log(saved.getId(), "BOOTSTRAP_DEMO_CLAIM", "system", "Demo claim created", null);
            return saved;
        });
        Map<String, Object> draft = jsons.readMap(claim.getDraftJson());
        ValidationSummary validationSummary = claimValidationService.validateDraft(draft);
        return new BootstrapClaimResponse(claim.getId(), claim.getClaimNo(), claim.getStatus().name(), claim.getVersion(), draft, claim.getReturnComment(), validationSummary, claimAccess.permissions(claim), claimAuditService.history(claim.getId()));
    }

    private Map<String, Object> defaultDraft() {
        Map<String, Object> draft = new LinkedHashMap<>();
        draft.put("applicantName", "");
        draft.put("applicantEmail", "");
        draft.put("email", "");
        draft.put("payeeName", "");
        draft.put("invoiceNo", "");
        draft.put("currency", "");
        draft.put("paymentCurrency", "");
        draft.put("amount", "");
        draft.put("totalAmount", "");
        draft.put("claimAmount", "");
        draft.put("purpose", "");
        draft.put("description", "");
        return draft;
    }
}
