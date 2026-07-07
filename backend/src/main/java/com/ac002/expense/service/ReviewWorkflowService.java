package com.ac002.expense.service;

import com.ac002.expense.dto.*;
import com.ac002.expense.entity.ClaimEntity;
import com.ac002.expense.entity.ClaimStatus;
import com.ac002.expense.repo.ClaimRepository;
import com.ac002.expense.security.UserContext;
import com.ac002.expense.security.UserRole;
import com.ac002.expense.util.AuditPayloads;
import com.ac002.expense.util.DraftFieldReader;
import com.ac002.expense.util.Jsons;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
public class ReviewWorkflowService {
    private final ClaimRepository claimRepository;
    private final Jsons jsons;
    private final ClaimValidationService claimValidationService;
    private final ClaimAuditService claimAuditService;
    private final ClaimAccessService claimAccess;
    private final ClaimSnapshotService claimSnapshotService;

    public ReviewWorkflowService(ClaimRepository claimRepository,
                                 Jsons jsons,
                                 ClaimValidationService claimValidationService,
                                 ClaimAuditService claimAuditService,
                                 ClaimAccessService claimAccess,
                                 ClaimSnapshotService claimSnapshotService) {
        this.claimRepository = claimRepository;
        this.jsons = jsons;
        this.claimValidationService = claimValidationService;
        this.claimAuditService = claimAuditService;
        this.claimAccess = claimAccess;
        this.claimSnapshotService = claimSnapshotService;
    }

    public List<ClaimQueueItemResponse> listApproverQueue(UserContext userContext) {
        claimAccess.requireRole(userContext, UserRole.APPROVER);
        return claimRepository.findAllByStatusInOrderByUpdatedAtDesc(
                        List.of(ClaimStatus.SUBMITTED, ClaimStatus.RETURNED,
                                ClaimStatus.APPROVED, ClaimStatus.COMPLETED))
                .stream().map(this::toQueueItemForApprover).toList();
    }

    public ApproverClaimDetailResponse getApproverClaim(Long claimId, UserContext userContext) {
        claimAccess.requireRole(userContext, UserRole.APPROVER);
        ClaimEntity claim = claimAccess.requireClaim(claimId);
        Map<String, Object> snapshot = claimSnapshotService.readSnapshot(
                claim.getSubmittedSnapshotJson(), claim.getDraftJson());
        return new ApproverClaimDetailResponse(
                claim.getId(),
                claim.getClaimNo(),
                claim.getStatus().name(),
                claim.getVersion(),
                snapshot,
                claim.getReturnComment(),
                claim.getSubmittedAt(),
                claim.getApprovedAt(),
                claimValidationService.validateDraft(snapshot),
                claimAccess.permissions(claim),
                claimAuditService.history(claimId)
        );
    }

    @Transactional
    public ApproveClaimResponse approve(Long claimId, ApproveClaimRequest request, UserContext userContext) {
        UserContext approver = claimAccess.requireRole(userContext, UserRole.APPROVER);
        String actor = claimAccess.requireActor(approver);

        ClaimEntity claim = claimAccess.requireClaim(claimId);
        claimAccess.requireStatus(claim, ClaimStatus.SUBMITTED);
        claimAccess.requireVersion(claim, request == null ? null : request.expectedVersion());

        Map<String, Object> snapshot = claimSnapshotService.readSnapshot(
                claim.getSubmittedSnapshotJson(), claim.getDraftJson());
        ValidationSummary validationSummary = claimValidationService.validateDraft(snapshot);
        if (validationSummary.hasErrors()) {
            throw new IllegalArgumentException(
                    "Cannot approve invalid submitted snapshot: " + String.join("; ", validationSummary.errors()));
        }

        claim.setStatus(ClaimStatus.APPROVED);
        claim.setApprovedSnapshotJson(jsons.write(snapshot));
        claim.setApprovedAt(OffsetDateTime.now());
        claim.setApprovedBy(actor);
        claim.setReturnComment(null);
        claim.setUpdatedAt(OffsetDateTime.now());
        claim.setVersion(claim.getVersion() + 1);
        claimAccess.save(claim);

        claimAuditService.log(claimId, "APPROVE", actor,
                request == null ? null : request.approverComment(),
                AuditPayloads.validation(validationSummary));

        return new ApproveClaimResponse(claim.getId(), claim.getClaimNo(), claim.getStatus().name(),
                claim.getVersion(), claim.getApprovedAt(), snapshot);
    }

    @Transactional
    public ReturnClaimResponse returnClaim(Long claimId, ReturnClaimRequest request, UserContext userContext) {
        UserContext approver = claimAccess.requireRole(userContext, UserRole.APPROVER);
        String actor = claimAccess.requireActor(approver);

        if (request == null || request.reason() == null || request.reason().isBlank()) {
            throw new IllegalArgumentException("Return reason is required");
        }

        ClaimEntity claim = claimAccess.requireClaim(claimId);
        claimAccess.requireStatus(claim, ClaimStatus.SUBMITTED);
        claimAccess.requireVersion(claim, request.expectedVersion());

        claim.setStatus(ClaimStatus.RETURNED);
        claim.setReturnComment(request.reason().trim());
        claim.setUpdatedAt(OffsetDateTime.now());
        claim.setVersion(claim.getVersion() + 1);
        claimAccess.save(claim);

        claimAuditService.log(claimId, "RETURN", actor, request.reason().trim(), null);

        return new ReturnClaimResponse(claim.getId(), claim.getClaimNo(), claim.getStatus().name(),
                claim.getVersion(), claim.getReturnComment());
    }

    public List<ClaimQueueItemResponse> listAccountsQueue(UserContext userContext) {
        claimAccess.requireRole(userContext, UserRole.ACCOUNTS);
        return claimRepository.findAllByStatusInOrderByUpdatedAtDesc(
                        List.of(ClaimStatus.APPROVED, ClaimStatus.COMPLETED))
                .stream().map(this::toQueueItemForAccounts).toList();
    }

    public AccountsClaimDetailResponse getAccountsClaim(Long claimId, UserContext userContext) {
        claimAccess.requireRole(userContext, UserRole.ACCOUNTS);
        ClaimEntity claim = claimAccess.requireClaim(claimId);
        Map<String, Object> approvedSnapshot = claimSnapshotService.readSnapshot(
                claim.getApprovedSnapshotJson(), claim.getSubmittedSnapshotJson());
        Map<String, Object> voucher = claimSnapshotService.readVoucherOrDefault(claim, approvedSnapshot);
        return new AccountsClaimDetailResponse(
                claim.getId(),
                claim.getClaimNo(),
                claim.getStatus().name(),
                claim.getVersion(),
                approvedSnapshot,
                voucher,
                claim.getApprovedAt(),
                claim.getCompletedAt(),
                claimValidationService.validateVoucher(approvedSnapshot, voucher),
                claimAccess.permissions(claim),
                claimAuditService.history(claimId)
        );
    }

    @Transactional
    public SaveVoucherResponse saveVoucher(Long claimId, SaveVoucherRequest request, UserContext userContext) {
        UserContext accountsUser = claimAccess.requireRole(userContext, UserRole.ACCOUNTS);
        String actor = claimAccess.requireActor(accountsUser);

        ClaimEntity claim = claimAccess.requireClaim(claimId);
        claimAccess.requireStatus(claim, ClaimStatus.APPROVED);
        claimAccess.requireVersion(claim, request == null ? null : request.expectedVersion());

        Map<String, Object> approvedSnapshot = claimSnapshotService.readSnapshot(
                claim.getApprovedSnapshotJson(), claim.getSubmittedSnapshotJson());
        Map<String, Object> voucher = claimSnapshotService.normalizeVoucher(request, approvedSnapshot);
        ValidationSummary validationSummary = claimValidationService.validateVoucher(approvedSnapshot, voucher);

        if (validationSummary.hasErrors()) {
            throw new IllegalArgumentException(
                    "Cannot save invalid voucher: " + String.join("; ", validationSummary.errors()));
        }

        claim.setVoucherJson(jsons.write(voucher));
        claim.setUpdatedAt(OffsetDateTime.now());
        claim.setVersion(claim.getVersion() + 1);
        claimAccess.save(claim);

        claimAuditService.log(claimId, "SAVE_VOUCHER", actor, null, AuditPayloads.validation(validationSummary));

        return new SaveVoucherResponse(claim.getId(), claim.getClaimNo(), claim.getStatus().name(),
                claim.getVersion(), voucher, validationSummary);
    }

    @Transactional
    public CompleteClaimResponse complete(Long claimId, CompleteClaimRequest request, UserContext userContext) {
        UserContext accountsUser = claimAccess.requireRole(userContext, UserRole.ACCOUNTS);
        String actor = claimAccess.requireActor(accountsUser);

        ClaimEntity claim = claimAccess.requireClaim(claimId);
        claimAccess.requireStatus(claim, ClaimStatus.APPROVED);
        claimAccess.requireVersion(claim, request == null ? null : request.expectedVersion());

        Map<String, Object> approvedSnapshot = claimSnapshotService.readSnapshot(
                claim.getApprovedSnapshotJson(), claim.getSubmittedSnapshotJson());
        Map<String, Object> voucher = claimSnapshotService.readVoucherOrDefault(claim, approvedSnapshot);
        ValidationSummary validationSummary = claimValidationService.validateVoucher(approvedSnapshot, voucher);

        if (validationSummary.hasErrors()) {
            throw new IllegalArgumentException(
                    "Cannot complete claim with invalid voucher: " + String.join("; ", validationSummary.errors()));
        }

        claim.setVoucherJson(jsons.write(voucher));
        claim.setStatus(ClaimStatus.COMPLETED);
        claim.setCompletedAt(OffsetDateTime.now());
        claim.setCompletedBy(actor);
        claim.setUpdatedAt(OffsetDateTime.now());
        claim.setVersion(claim.getVersion() + 1);
        claimAccess.save(claim);

        claimAuditService.log(claimId, "COMPLETE", actor, "Claim completed", AuditPayloads.validation(validationSummary));

        return new CompleteClaimResponse(claim.getId(), claim.getClaimNo(), claim.getStatus().name(),
                claim.getVersion(), claim.getCompletedAt());
    }

    private ClaimQueueItemResponse toQueueItemForApprover(ClaimEntity claim) {
        Map<String, Object> snapshot = claimSnapshotService.readSnapshot(
                claim.getSubmittedSnapshotJson(), claim.getDraftJson());
        return toQueueItem(claim, snapshot);
    }

    private ClaimQueueItemResponse toQueueItemForAccounts(ClaimEntity claim) {
        Map<String, Object> snapshot = claimSnapshotService.readSnapshot(
                claim.getApprovedSnapshotJson(), claim.getSubmittedSnapshotJson());
        return toQueueItem(claim, snapshot);
    }

    private ClaimQueueItemResponse toQueueItem(ClaimEntity claim, Map<String, Object> payload) {
        return new ClaimQueueItemResponse(
                claim.getId(),
                claim.getClaimNo(),
                claim.getStatus().name(),
                claim.getVersion(),
                DraftFieldReader.firstString(payload, "applicantName"),
                DraftFieldReader.firstString(payload, "payeeName"),
                DraftFieldReader.firstString(payload, "currency", "paymentCurrency"),
                DraftFieldReader.firstValue(payload, "amount", "totalAmount", "claimAmount"),
                DraftFieldReader.firstString(payload, "purpose", "description"),
                claim.getSubmittedAt(),
                claim.getApprovedAt(),
                claim.getUpdatedAt()
        );
    }
}
