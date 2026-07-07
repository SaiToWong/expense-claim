package com.ac002.expense.dto;

import java.util.List;

public record TriggerAttachmentAnalysisResponse(
        Long claimId,
        Long claimVersion,
        List<Long> attachmentIds,
        Boolean analysisRequested,
        Long analysisTaskId,
        String analysisRequestId,
        String status
) {}
