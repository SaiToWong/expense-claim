package com.ac002.expense.service;

import com.ac002.expense.dto.AnalysisTaskResponse;
import com.ac002.expense.entity.AnalysisTaskStatus;
import com.ac002.expense.entity.ClaimAnalysisTaskEntity;
import com.ac002.expense.repo.ClaimAnalysisTaskRepository;
import com.ac002.expense.util.Jsons;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AnalysisTaskServiceImpl implements AnalysisTaskService {
    private final ClaimAnalysisTaskRepository repository;
    private final Jsons jsons;

    public AnalysisTaskServiceImpl(ClaimAnalysisTaskRepository repository, Jsons jsons) {
        this.repository = repository;
        this.jsons = jsons;
    }

    @Override
    @Transactional
    public AnalysisTaskResponse createAcceptedTask(Long claimId, Collection<Long> attachmentIds, String actor) {
        ClaimAnalysisTaskEntity entity = new ClaimAnalysisTaskEntity();
        entity.setClaimId(claimId);
        entity.setRequestId(UUID.randomUUID().toString());
        entity.setAttachmentIdsJson(jsons.write(attachmentIds));
        entity.setStatus(AnalysisTaskStatus.PENDING);
        entity.setTriggeredBy(actor == null || actor.isBlank() ? "system" : actor);
        entity.setAcceptedAt(OffsetDateTime.now());
        repository.save(entity);
        return toResponse(entity);
    }

    @Override @Transactional
    public void markRunning(String requestId) {
        ClaimAnalysisTaskEntity entity = repository.findByRequestId(requestId).orElseThrow(() -> new IllegalArgumentException("Task not found"));
        entity.setStatus(AnalysisTaskStatus.RUNNING);
        entity.setStartedAt(OffsetDateTime.now());
        repository.save(entity);
    }

    @Override @Transactional
    public void markSucceeded(String requestId, Map<String, Object> result) {
        ClaimAnalysisTaskEntity entity = repository.findByRequestId(requestId).orElseThrow(() -> new IllegalArgumentException("Task not found"));
        entity.setStatus(AnalysisTaskStatus.SUCCEEDED);
        entity.setFinishedAt(OffsetDateTime.now());
        entity.setAnalysisRunId(result.get("analysisRunId") == null ? null : Long.valueOf(String.valueOf(result.get("analysisRunId"))));
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("suggestionCount", result.getOrDefault("suggestionCount", 0));
        summary.put("requiresManualReview", result.getOrDefault("requiresManualReview", false));
        summary.put("issues", result.getOrDefault("issues", java.util.List.of()));
        entity.setResultSummaryJson(jsons.write(summary));
        entity.setErrorMessage(null);
        repository.save(entity);
    }

    @Override @Transactional
    public void markFailed(String requestId, Exception exception) {
        ClaimAnalysisTaskEntity entity = repository.findByRequestId(requestId).orElseThrow(() -> new IllegalArgumentException("Task not found"));
        entity.setStatus(AnalysisTaskStatus.FAILED);
        entity.setFinishedAt(OffsetDateTime.now());
        entity.setErrorMessage(exception == null ? "Unknown analysis failure" : exception.getMessage());
        repository.save(entity);
    }

    @Override
    public AnalysisTaskResponse getTask(Long taskId) {
        return toResponse(repository.findById(taskId).orElseThrow(() -> new IllegalArgumentException("Task not found: " + taskId)));
    }

    private AnalysisTaskResponse toResponse(ClaimAnalysisTaskEntity entity) {
        return new AnalysisTaskResponse(entity.getId(), entity.getClaimId(), entity.getRequestId(), jsons.readLongList(entity.getAttachmentIdsJson()), entity.getStatus().name(), entity.getTriggeredBy(), entity.getAcceptedAt(), entity.getStartedAt(), entity.getFinishedAt(), entity.getAnalysisRunId(), jsons.readMap(entity.getResultSummaryJson()), entity.getErrorMessage());
    }
}
