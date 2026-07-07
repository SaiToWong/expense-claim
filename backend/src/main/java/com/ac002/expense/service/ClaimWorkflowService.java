package com.ac002.expense.service;

import com.ac002.expense.dto.*;
import com.ac002.expense.entity.ClaimEntity;
import com.ac002.expense.entity.ClaimFieldSuggestionEntity;
import com.ac002.expense.entity.ClaimStatus;
import com.ac002.expense.repo.ClaimActionLogRepository;
import com.ac002.expense.repo.ClaimAnalysisRunRepository;
import com.ac002.expense.repo.ClaimFieldSuggestionRepository;
import com.ac002.expense.repo.ClaimRepository;
import com.ac002.expense.security.UserContext;
import com.ac002.expense.security.UserRole;
import com.ac002.expense.util.AuditPayloads;
import com.ac002.expense.util.DraftFieldReader;
import com.ac002.expense.util.Jsons;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.*;

@Service
public class ClaimWorkflowService {
    private static final String ACTIVE_DRAFT_EXISTS_MESSAGE =
            "You already have an active draft. Please submit it before creating a new one.";

    private final ClaimAnalysisRunRepository claimAnalysisRunRepository;
    private final ClaimFieldSuggestionRepository claimFieldSuggestionRepository;
    private final ClaimActionLogRepository claimActionLogRepository;
    private final ClaimRepository claimRepository;
    private final Jsons jsons;
    private final ClaimValidationService claimValidationService;
    private final ClaimAuditService claimAuditService;
    private final ClaimAccessService claimAccess;

    public ClaimWorkflowService(ClaimAnalysisRunRepository claimAnalysisRunRepository,
                                ClaimFieldSuggestionRepository claimFieldSuggestionRepository,
                                ClaimActionLogRepository claimActionLogRepository,
                                ClaimRepository claimRepository,
                                Jsons jsons,
                                ClaimValidationService claimValidationService,
                                ClaimAuditService claimAuditService,
                                ClaimAccessService claimAccess) {
        this.claimAnalysisRunRepository = claimAnalysisRunRepository;
        this.claimFieldSuggestionRepository = claimFieldSuggestionRepository;
        this.claimActionLogRepository = claimActionLogRepository;
        this.claimRepository = claimRepository;
        this.jsons = jsons;
        this.claimValidationService = claimValidationService;
        this.claimAuditService = claimAuditService;
        this.claimAccess = claimAccess;
    }

    public ClaimViewResponse getClaim(Long claimId, UserContext userContext) {
        requireAuthenticated(userContext);
        userContext.requireAnyRole(UserRole.APPLICANT, UserRole.APPROVER, UserRole.ACCOUNTS);
        claimAccess.requireClaimReadAccess(userContext, claimId);
        ClaimEntity claim = claimAccess.requireClaim(claimId);
        return toClaimView(claim);
    }

    private UserContext requireAuthenticated(UserContext userContext) {
        if (userContext == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authentication required");
        }
        return userContext;
    }

    public List<ClaimQueueItemResponse> listMyClaims(UserContext userContext) {
        UserContext applicant = claimAccess.requireRole(userContext, UserRole.APPLICANT);
        String actor = claimAccess.requireActor(applicant);
        List<Long> ownedClaimIds = claimActionLogRepository.findClaimIdsCreatedBy(actor);
        if (ownedClaimIds.isEmpty()) {
            return List.of();
        }
        return claimRepository.findAllByIdInOrderByUpdatedAtDesc(ownedClaimIds).stream()
                .map(this::toQueueItem)
                .toList();
    }

    private ClaimQueueItemResponse toQueueItem(ClaimEntity claim) {
        Map<String, Object> draft = jsons.readMap(claim.getDraftJson());
        return new ClaimQueueItemResponse(
                claim.getId(),
                claim.getClaimNo(),
                claim.getStatus().name(),
                claim.getVersion(),
                DraftFieldReader.firstString(draft, "applicantName"),
                DraftFieldReader.firstString(draft, "payeeName"),
                DraftFieldReader.firstString(draft, "currency", "paymentCurrency"),
                DraftFieldReader.firstValue(draft, "amount", "totalAmount", "claimAmount"),
                DraftFieldReader.firstString(draft, "purpose", "description"),
                claim.getSubmittedAt(),
                claim.getApprovedAt(),
                claim.getUpdatedAt()
        );
    }

    @Transactional
    public ClaimViewResponse createClaim(UserContext userContext) {
        UserContext applicant = claimAccess.requireRole(userContext, UserRole.APPLICANT);
        String actor = claimAccess.requireActor(applicant);
        requireNoActiveDraft(actor);

        OffsetDateTime now = OffsetDateTime.now();
        ClaimEntity claim = new ClaimEntity();
        claim.setClaimNo("TEMP-" + UUID.randomUUID().toString().replace("-", ""));
        claim.setStatus(ClaimStatus.DRAFT);
        claim.setVersion(1L);
        claim.setDraftJson(jsons.write(defaultDraft()));
        claim.setCreatedAt(now);
        claim.setUpdatedAt(now);
        claim = claimAccess.save(claim);
        claim.setClaimNo(String.format("CLM-%04d", claim.getId()));
        claim = claimAccess.save(claim);

        claimAuditService.log(claim.getId(), "CREATE_CLAIM", actor, "New draft claim created", null);
        return toClaimView(claim);
    }

    private void requireNoActiveDraft(String actor) {
        List<Long> ownedClaimIds = claimActionLogRepository.findClaimIdsCreatedBy(actor);
        if (!ownedClaimIds.isEmpty()
                && claimRepository.existsByStatusAndIdIn(ClaimStatus.DRAFT, ownedClaimIds)) {
            throw new IllegalArgumentException(ACTIVE_DRAFT_EXISTS_MESSAGE);
        }
    }

    private ClaimViewResponse toClaimView(ClaimEntity claim) {
        Map<String, Object> draft = jsons.readMap(claim.getDraftJson());
        return new ClaimViewResponse(
                claim.getId(),
                claim.getClaimNo(),
                claim.getStatus().name(),
                claim.getVersion(),
                draft,
                claim.getReturnComment(),
                claimValidationService.validateDraft(draft),
                claimAccess.permissions(claim),
                claimAuditService.history(claim.getId())
        );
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

    @Transactional
    public SaveDraftResponse saveDraft(Long claimId, SaveDraftRequest request, UserContext userContext) {
        UserContext applicant = claimAccess.requireRole(userContext, UserRole.APPLICANT);
        String actor = claimAccess.requireActor(applicant);
        claimAccess.requireApplicantOwnership(actor, claimId);
        if (request == null || request.draft() == null) {
            throw new IllegalArgumentException("draft payload is required");
        }
        ClaimEntity claim = claimAccess.requireClaim(claimId);
        claimAccess.requireApplicantEditable(claim);
        claimAccess.requireVersion(claim, request.expectedVersion());
        ValidationSummary validationSummary = claimValidationService.validateDraft(request.draft());
        claim.setDraftJson(jsons.write(new LinkedHashMap<>(request.draft())));
        claim.setUpdatedAt(OffsetDateTime.now());
        claim.setVersion(claim.getVersion() + 1);
        claimAccess.save(claim);
        claimAuditService.log(claimId, "SAVE_DRAFT", actor, null, AuditPayloads.validation(validationSummary));
        return new SaveDraftResponse(claim.getId(), claim.getClaimNo(), claim.getStatus().name(), claim.getVersion(),
                jsons.readMap(claim.getDraftJson()), validationSummary);
    }

    @Transactional
    public ApplySuggestionsResponse applySuggestions(Long claimId, ApplySuggestionsRequest request, UserContext userContext) {
        UserContext applicant = claimAccess.requireRole(userContext, UserRole.APPLICANT);
        String actor = claimAccess.requireActor(applicant);
        claimAccess.requireApplicantOwnership(actor, claimId);

        if (request == null || request.applyMode() == null || request.applyMode().isBlank()) {
            throw new IllegalArgumentException("applyMode is required");
        }
        ClaimEntity claim = claimAccess.requireClaim(claimId);
        claimAccess.requireApplicantEditable(claim);
        claimAccess.requireVersion(claim, request.expectedVersion());
        Long runId = claimAnalysisRunRepository.findTopByClaimIdOrderByTriggeredAtDesc(claimId)
                .orElseThrow(() -> new IllegalArgumentException("No analysis run found for claim"))
                .getId();
        List<ClaimFieldSuggestionEntity> suggestions =
                claimFieldSuggestionRepository.findAllByClaimIdAndAnalysisRunIdOrderByIdAsc(claimId, runId);
        Map<String, Object> draft = new LinkedHashMap<>(jsons.readMap(claim.getDraftJson()));
        List<String> accepted = request.acceptedFieldKeys() == null ? List.of() : request.acceptedFieldKeys();
        String mode = request.applyMode().trim().toUpperCase(Locale.ROOT);
        List<Map<String, Object>> applied = new ArrayList<>();
        List<Map<String, Object>> skipped = new ArrayList<>();

        for (ClaimFieldSuggestionEntity suggestion : suggestions) {
            String key = suggestion.getFieldKey();
            Object newValue = jsons.readValue(suggestion.getSuggestedValueJson());
            Object oldValue = draft.get(key);
            boolean blank = oldValue == null || String.valueOf(oldValue).isBlank();
            boolean shouldApply = switch (mode) {
                case "BLANK_ONLY" -> blank;
                case "MANUAL_ACCEPT" -> accepted.contains(key);
                case "FORCE_REPLACE" -> true;
                default -> throw new IllegalArgumentException("Unsupported applyMode: " + mode);
            };
            if (shouldApply) {
                draft.put(key, newValue);
                applied.add(changeMap(key, oldValue, newValue, suggestion, mode));
            } else {
                skipped.add(skipMap(key, newValue, suggestion, blank ? "not-selected" : "existing-value-present"));
            }
        }

        claim.setDraftJson(jsons.write(draft));
        claim.setUpdatedAt(OffsetDateTime.now());
        claim.setVersion(claim.getVersion() + 1);
        claimAccess.save(claim);
        claimAuditService.log(claimId, "APPLY_SUGGESTIONS", actor, mode,
                Map.of("applied", applied.size(), "skipped", skipped.size(), "analysisRunId", runId));
        return new ApplySuggestionsResponse(draft, claim.getVersion(), applied, skipped);
    }

    @Transactional
    public SubmitClaimResponse submitClaim(Long claimId, SubmitClaimRequest request, UserContext userContext) {
        UserContext applicant = claimAccess.requireRole(userContext, UserRole.APPLICANT);
        String actor = claimAccess.requireActor(applicant);
        claimAccess.requireApplicantOwnership(actor, claimId);

        ClaimEntity claim = claimAccess.requireClaim(claimId);
        claimAccess.requireApplicantEditable(claim);
        claimAccess.requireVersion(claim, request == null ? null : request.expectedVersion());
        Map<String, Object> draft = jsons.readMap(claim.getDraftJson());
        ValidationSummary summary = claimValidationService.validateDraft(draft);
        if (summary.hasErrors()) {
            throw new IllegalArgumentException("Submit validation failed: " + String.join("; ", summary.errors()));
        }
        claim.setStatus(ClaimStatus.SUBMITTED);
        claim.setSubmittedAt(OffsetDateTime.now());
        claim.setSubmittedSnapshotJson(jsons.write(draft));
        claim.setReturnComment(null);
        claim.setUpdatedAt(OffsetDateTime.now());
        claim.setVersion(claim.getVersion() + 1);
        claimAccess.save(claim);
        claimAuditService.log(claimId, "SUBMIT", actor, "Submitted for approval", AuditPayloads.validation(summary));
        return new SubmitClaimResponse(claim.getId(), claim.getClaimNo(), claim.getStatus().name(), claim.getVersion(),
                claim.getId(), claim.getSubmittedAt(), summary);
    }

    private Map<String, Object> changeMap(String key, Object oldValue, Object newValue,
                                          ClaimFieldSuggestionEntity suggestion, String reason) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("fieldKey", key);
        map.put("oldValue", oldValue);
        map.put("newValue", newValue);
        map.put("reason", reason);
        map.put("confidence", suggestion.getConfidence());
        map.put("sourceSnippet", suggestion.getSourceSnippet());
        map.put("sourceAttachmentId", suggestion.getSourceAttachmentId());
        map.put("sourcePage", suggestion.getSourcePage());
        return map;
    }

    private Map<String, Object> skipMap(String key, Object suggestedValue,
                                        ClaimFieldSuggestionEntity suggestion, String reason) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("fieldKey", key);
        map.put("suggestedValue", suggestedValue);
        map.put("reason", reason);
        map.put("confidence", suggestion.getConfidence());
        map.put("sourceSnippet", suggestion.getSourceSnippet());
        map.put("sourceAttachmentId", suggestion.getSourceAttachmentId());
        map.put("sourcePage", suggestion.getSourcePage());
        return map;
    }
}
