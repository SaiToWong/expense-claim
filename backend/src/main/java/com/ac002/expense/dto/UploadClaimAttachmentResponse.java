package com.ac002.expense.dto;

public record UploadClaimAttachmentResponse(
        Long claimId,
        Long claimVersion,
        Long attachmentId,
        String attachmentType,
        String fileName,
        String contentType,
        Long fileSize,
        Boolean analysisRequested,
        Long analysisTaskId,
        String analysisRequestId,
        String status
) {}
