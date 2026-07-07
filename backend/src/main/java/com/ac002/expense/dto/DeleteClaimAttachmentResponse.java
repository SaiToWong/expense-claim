package com.ac002.expense.dto;

public record DeleteClaimAttachmentResponse(
        Long claimId,
        Long claimVersion,
        Long attachmentId,
        Boolean deleted,
        String status
) {}
