package com.ac002.expense.service;

import com.ac002.expense.dto.*;
import com.ac002.expense.entity.ClaimAttachmentEntity;
import com.ac002.expense.entity.ClaimEntity;
import com.ac002.expense.repo.ClaimAttachmentRepository;
import com.ac002.expense.util.MultipartFilenameUtils;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AttachmentService {
    private final ClaimAttachmentRepository attachmentRepository;
    private final ObjectStorageService objectStorageService;
    private final AnalysisTaskService analysisTaskService;
    private final AsyncDocumentAnalysisKickoffService asyncKickoffService;
    private final ClaimAuditService claimAuditService;
    private final ClaimAccessService claimAccess;

    public AttachmentService(ClaimAttachmentRepository attachmentRepository,
                             ObjectStorageService objectStorageService,
                             AnalysisTaskService analysisTaskService,
                             AsyncDocumentAnalysisKickoffService asyncKickoffService,
                             ClaimAuditService claimAuditService,
                             ClaimAccessService claimAccess) {
        this.attachmentRepository = attachmentRepository;
        this.objectStorageService = objectStorageService;
        this.analysisTaskService = analysisTaskService;
        this.asyncKickoffService = asyncKickoffService;
        this.claimAuditService = claimAuditService;
        this.claimAccess = claimAccess;
    }

    public List<AttachmentItemResponse> listAttachments(Long claimId) {
        claimAccess.requireExists(claimId);
        return attachmentRepository.findAllByClaimIdAndDeletedFlagFalseOrderByUploadedAtDesc(claimId).stream()
                .map(a -> new AttachmentItemResponse(
                        a.getId(), a.getClaimId(), a.getAttachmentType(), a.getOriginalFileName(),
                        a.getContentType(), a.getFileSize(), a.getPageCount(), a.getUploadedBy(), a.getUploadedAt()))
                .toList();
    }

    @Transactional
    public UploadClaimAttachmentResponse uploadAttachment(Long claimId, UploadClaimAttachmentForm form, String actor) {
        if (form == null) {
            throw new IllegalArgumentException("upload form is required");
        }
        ClaimEntity claim = claimAccess.requireClaim(claimId);
        claimAccess.requireApplicantEditable(claim);
        claimAccess.requireVersion(claim, form.getExpectedVersion());
        if (form.getFile() == null || form.getFile().isEmpty()) {
            throw new IllegalArgumentException("file must not be empty");
        }
        try {
            byte[] bytes = form.getFile().getBytes();
            if (bytes.length == 0) {
                throw new IllegalArgumentException("file must not be empty");
            }
            String fileName = MultipartFilenameUtils.sanitizeForStorage(
                    MultipartFilenameUtils.decodeOriginalFilename(form.getFile()));
            String storageKey = buildStorageKey(claimId, fileName);
            objectStorageService.write(storageKey, bytes);

            ClaimAttachmentEntity entity = new ClaimAttachmentEntity();
            entity.setClaimId(claimId);
            entity.setAttachmentType(form.getAttachmentType() == null || form.getAttachmentType().isBlank()
                    ? "SUPPORTING_DOCUMENT"
                    : form.getAttachmentType().trim().toUpperCase(Locale.ROOT));
            entity.setOriginalFileName(fileName);
            entity.setContentType(form.getFile().getContentType() == null
                    ? "application/octet-stream" : form.getFile().getContentType());
            entity.setStorageKey(storageKey);
            entity.setFileSize((long) bytes.length);
            entity.setUploadedBy(actor == null || actor.isBlank() ? "system" : actor);
            entity.setUploadedAt(OffsetDateTime.now());
            entity.setDeletedFlag(false);
            attachmentRepository.save(entity);

            bumpClaimVersion(claim);
            String safeActor = actor == null || actor.isBlank() ? "web-user" : actor;
            claimAuditService.log(claimId, "ATTACHMENT_UPLOAD", safeActor, fileName, Map.of(
                    "attachmentId", entity.getId(),
                    "contentType", entity.getContentType(),
                    "size", entity.getFileSize()));

            if (Boolean.TRUE.equals(form.getKickoffAnalysis())) {
                AnalysisTaskResponse task = analysisTaskService.createAcceptedTask(
                        claimId, List.of(entity.getId()), safeActor);
                asyncKickoffService.kickoff(task.requestId(), claimId, List.of(entity.getId()), safeActor);
                claimAuditService.log(claimId, "ANALYSIS_ACCEPTED", safeActor, "Auto analysis accepted", Map.of(
                        "taskId", task.taskId(), "requestId", task.requestId(),
                        "attachmentIds", List.of(entity.getId())));
                return new UploadClaimAttachmentResponse(
                        claimId, claim.getVersion(), entity.getId(), entity.getAttachmentType(), entity.getOriginalFileName(),
                        entity.getContentType(), entity.getFileSize(), true, task.taskId(), task.requestId(),
                        "UPLOADED_AND_ANALYSIS_ACCEPTED");
            }
            return new UploadClaimAttachmentResponse(
                    claimId, claim.getVersion(), entity.getId(), entity.getAttachmentType(), entity.getOriginalFileName(),
                    entity.getContentType(), entity.getFileSize(), false, null, null, "UPLOADED");
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to upload attachment: " + e.getMessage(), e);
        }
    }

    @Transactional
    public DeleteClaimAttachmentResponse deleteAttachment(Long claimId, Long attachmentId) {
        if (attachmentId == null) {
            throw new IllegalArgumentException("attachmentId is required");
        }
        ClaimEntity claim = claimAccess.requireClaim(claimId);
        claimAccess.requireApplicantEditable(claim);
        ClaimAttachmentEntity attachment = attachmentRepository
                .findByIdAndClaimIdAndDeletedFlagFalse(attachmentId, claimId)
                .orElseThrow(() -> new IllegalArgumentException("Attachment not found: " + attachmentId));
        attachment.setDeletedFlag(true);
        attachmentRepository.save(attachment);
        bumpClaimVersion(claim);
        claimAuditService.log(claimId, "ATTACHMENT_DELETE", "web-user",
                attachment.getOriginalFileName(), Map.of("attachmentId", attachmentId));
        return new DeleteClaimAttachmentResponse(claimId, claim.getVersion(), attachmentId, true, "DELETED");
    }

    @Transactional
    public TriggerAttachmentAnalysisResponse triggerAnalysis(
            Long claimId, TriggerAttachmentAnalysisRequest request, String actor) {
        if (request == null || request.attachmentIds() == null || request.attachmentIds().isEmpty()) {
            throw new IllegalArgumentException("attachmentIds must not be empty");
        }
        ClaimEntity claim = claimAccess.requireClaim(claimId);
        claimAccess.requireApplicantEditable(claim);
        claimAccess.requireVersion(claim, request.expectedVersion());
        var attachments = attachmentRepository.findAllByClaimIdAndIdInAndDeletedFlagFalse(
                claimId, request.attachmentIds());
        if (attachments.size() != request.attachmentIds().size()) {
            throw new IllegalArgumentException("Some attachments are missing or deleted");
        }
        String safeActor = actor == null || actor.isBlank() ? "web-user" : actor;
        AnalysisTaskResponse task = analysisTaskService.createAcceptedTask(
                claimId, request.attachmentIds(), safeActor);
        asyncKickoffService.kickoff(task.requestId(), claimId, request.attachmentIds(), safeActor);
        bumpClaimVersion(claim);
        claimAuditService.log(claimId, "ANALYSIS_ACCEPTED", safeActor, "Manual reanalysis accepted", Map.of(
                "taskId", task.taskId(), "requestId", task.requestId(),
                "attachmentIds", request.attachmentIds()));
        return new TriggerAttachmentAnalysisResponse(
                claimId, claim.getVersion(), request.attachmentIds(), true, task.taskId(), task.requestId(), "ANALYSIS_ACCEPTED");
    }

    private void bumpClaimVersion(ClaimEntity claim) {
        claim.setUpdatedAt(OffsetDateTime.now());
        claim.setVersion(claim.getVersion() + 1);
        claimAccess.save(claim);
    }

    private String buildStorageKey(Long claimId, String fileName) {
        return "claims/" + claimId + "/attachments/"
                + OffsetDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd")) + "/"
                + UUID.randomUUID().toString().replace("-", "") + "-" + fileName;
    }
}
