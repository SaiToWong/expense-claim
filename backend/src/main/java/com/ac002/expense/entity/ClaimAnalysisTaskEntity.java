package com.ac002.expense.entity;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "claim_analysis_task")
public class ClaimAnalysisTaskEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "claim_id", nullable = false)
    private Long claimId;
    @Column(name = "request_id", nullable = false, unique = true, length = 64)
    private String requestId;
    @Column(name = "attachment_ids_json", columnDefinition = "text")
    private String attachmentIdsJson;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AnalysisTaskStatus status;
    @Column(name = "triggered_by", length = 100)
    private String triggeredBy;
    @Column(name = "accepted_at", nullable = false)
    private OffsetDateTime acceptedAt;
    @Column(name = "started_at")
    private OffsetDateTime startedAt;
    @Column(name = "finished_at")
    private OffsetDateTime finishedAt;
    @Column(name = "analysis_run_id")
    private Long analysisRunId;
    @Column(name = "result_summary_json", columnDefinition = "text")
    private String resultSummaryJson;
    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getClaimId() { return claimId; }
    public void setClaimId(Long claimId) { this.claimId = claimId; }
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
    public String getAttachmentIdsJson() { return attachmentIdsJson; }
    public void setAttachmentIdsJson(String attachmentIdsJson) { this.attachmentIdsJson = attachmentIdsJson; }
    public AnalysisTaskStatus getStatus() { return status; }
    public void setStatus(AnalysisTaskStatus status) { this.status = status; }
    public String getTriggeredBy() { return triggeredBy; }
    public void setTriggeredBy(String triggeredBy) { this.triggeredBy = triggeredBy; }
    public OffsetDateTime getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(OffsetDateTime acceptedAt) { this.acceptedAt = acceptedAt; }
    public OffsetDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(OffsetDateTime startedAt) { this.startedAt = startedAt; }
    public OffsetDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(OffsetDateTime finishedAt) { this.finishedAt = finishedAt; }
    public Long getAnalysisRunId() { return analysisRunId; }
    public void setAnalysisRunId(Long analysisRunId) { this.analysisRunId = analysisRunId; }
    public String getResultSummaryJson() { return resultSummaryJson; }
    public void setResultSummaryJson(String resultSummaryJson) { this.resultSummaryJson = resultSummaryJson; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
