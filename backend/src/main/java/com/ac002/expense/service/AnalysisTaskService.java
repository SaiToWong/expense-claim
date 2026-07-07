package com.ac002.expense.service;

import com.ac002.expense.dto.AnalysisTaskResponse;

import java.util.Collection;
import java.util.Map;

public interface AnalysisTaskService {
    AnalysisTaskResponse createAcceptedTask(Long claimId, Collection<Long> attachmentIds, String actor);
    void markRunning(String requestId);
    void markSucceeded(String requestId, Map<String, Object> result);
    void markFailed(String requestId, Exception exception);
    AnalysisTaskResponse getTask(Long taskId);
}
