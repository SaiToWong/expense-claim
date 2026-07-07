package com.ac002.expense.entity;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "claim")
public class ClaimEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "claim_no", nullable = false, unique = true, length = 64)
    private String claimNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ClaimStatus status;

    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "draft_json", columnDefinition = "text")
    private String draftJson;

    @Column(name = "submitted_snapshot_json", columnDefinition = "text")
    private String submittedSnapshotJson;

    @Column(name = "approved_snapshot_json", columnDefinition = "text")
    private String approvedSnapshotJson;

    @Column(name = "voucher_json", columnDefinition = "text")
    private String voucherJson;

    @Column(name = "return_comment", columnDefinition = "text")
    private String returnComment;

    @Column(name = "submitted_at")
    private OffsetDateTime submittedAt;

    @Column(name = "approved_at")
    private OffsetDateTime approvedAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "completed_by", length = 100)
    private String completedBy;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getClaimNo() { return claimNo; }
    public void setClaimNo(String claimNo) { this.claimNo = claimNo; }
    public ClaimStatus getStatus() { return status; }
    public void setStatus(ClaimStatus status) { this.status = status; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public String getDraftJson() { return draftJson; }
    public void setDraftJson(String draftJson) { this.draftJson = draftJson; }
    public String getSubmittedSnapshotJson() { return submittedSnapshotJson; }
    public void setSubmittedSnapshotJson(String submittedSnapshotJson) { this.submittedSnapshotJson = submittedSnapshotJson; }
    public String getApprovedSnapshotJson() { return approvedSnapshotJson; }
    public void setApprovedSnapshotJson(String approvedSnapshotJson) { this.approvedSnapshotJson = approvedSnapshotJson; }
    public String getVoucherJson() { return voucherJson; }
    public void setVoucherJson(String voucherJson) { this.voucherJson = voucherJson; }
    public String getReturnComment() { return returnComment; }
    public void setReturnComment(String returnComment) { this.returnComment = returnComment; }
    public OffsetDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(OffsetDateTime submittedAt) { this.submittedAt = submittedAt; }
    public OffsetDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(OffsetDateTime approvedAt) { this.approvedAt = approvedAt; }
    public OffsetDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(OffsetDateTime completedAt) { this.completedAt = completedAt; }
    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    public String getCompletedBy() { return completedBy; }
    public void setCompletedBy(String completedBy) { this.completedBy = completedBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
