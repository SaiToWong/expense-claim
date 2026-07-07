package com.ac002.expense.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;

@Service
public class AsyncDocumentAnalysisKickoffService {
    private final DocumentAnalysisService documentAnalysisService;
    private final AnalysisTaskService analysisTaskService;

    public AsyncDocumentAnalysisKickoffService(DocumentAnalysisService documentAnalysisService, AnalysisTaskService analysisTaskService) {
        this.documentAnalysisService = documentAnalysisService;
        this.analysisTaskService = analysisTaskService;
    }

    @Async("analysisExecutor")
    public void kickoff(String requestId, Long claimId, Collection<Long> attachmentIds, String actor) {
        try {
            analysisTaskService.markRunning(requestId);
            Map<String, Object> result = documentAnalysisService.analyze(claimId, attachmentIds, actor);
            analysisTaskService.markSucceeded(requestId, result);
        } catch (Exception e) {
            analysisTaskService.markFailed(requestId, e);
        }
    }
}
