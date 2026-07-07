package com.ac002.expense.controller;

import com.ac002.expense.dto.*;
import com.ac002.expense.service.AttachmentService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/claims/{claimId}/attachments")
public class AttachmentController {
    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @GetMapping
    public List<AttachmentItemResponse> list(@PathVariable Long claimId) {
        return attachmentService.listAttachments(claimId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadClaimAttachmentResponse upload(@PathVariable Long claimId, @ModelAttribute UploadClaimAttachmentForm form) {
        return attachmentService.uploadAttachment(claimId, form, "web-user");
    }

    @DeleteMapping("/{attachmentId}")
    public DeleteClaimAttachmentResponse delete(@PathVariable Long claimId, @PathVariable Long attachmentId) {
        return attachmentService.deleteAttachment(claimId, attachmentId);
    }

    @PostMapping("/analysis")
    public TriggerAttachmentAnalysisResponse reanalyze(@PathVariable Long claimId, @Valid @RequestBody TriggerAttachmentAnalysisRequest request) {
        return attachmentService.triggerAnalysis(claimId, request, "web-user");
    }
}
