package com.ac002.expense.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "claim_field_suggestion")
public class ClaimFieldSuggestionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "claim_id", nullable = false)
    private Long claimId;
    @Column(name = "analysis_run_id", nullable = false)
    private Long analysisRunId;
    @Column(name = "field_key", nullable = false, length = 100)
    private String fieldKey;
    @Column(name = "suggested_value_json", columnDefinition = "text")
    private String suggestedValueJson;
    @Column(name = "source_snippet", columnDefinition = "text")
    private String sourceSnippet;
    @Column(name = "confidence", precision = 6, scale = 4)
    private BigDecimal confidence;
    @Column(name = "source_attachment_id")
    private Long sourceAttachmentId;
    @Column(name = "source_page")
    private Integer sourcePage;
    @Column(name = "created_by", length = 100)
    private String createdBy;
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getClaimId() { return claimId; }
    public void setClaimId(Long claimId) { this.claimId = claimId; }
    public Long getAnalysisRunId() { return analysisRunId; }
    public void setAnalysisRunId(Long analysisRunId) { this.analysisRunId = analysisRunId; }
    public String getFieldKey() { return fieldKey; }
    public void setFieldKey(String fieldKey) { this.fieldKey = fieldKey; }
    public String getSuggestedValueJson() { return suggestedValueJson; }
    public void setSuggestedValueJson(String suggestedValueJson) { this.suggestedValueJson = suggestedValueJson; }
    public String getSourceSnippet() { return sourceSnippet; }
    public void setSourceSnippet(String sourceSnippet) { this.sourceSnippet = sourceSnippet; }
    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }
    public Long getSourceAttachmentId() { return sourceAttachmentId; }
    public void setSourceAttachmentId(Long sourceAttachmentId) { this.sourceAttachmentId = sourceAttachmentId; }
    public Integer getSourcePage() { return sourcePage; }
    public void setSourcePage(Integer sourcePage) { this.sourcePage = sourcePage; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
