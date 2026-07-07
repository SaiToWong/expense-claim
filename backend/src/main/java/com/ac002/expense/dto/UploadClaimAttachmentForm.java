package com.ac002.expense.dto;

import org.springframework.web.multipart.MultipartFile;

public class UploadClaimAttachmentForm {
    private Long expectedVersion;
    private String attachmentType;
    private Boolean kickoffAnalysis = Boolean.TRUE;
    private MultipartFile file;

    public Long getExpectedVersion() { return expectedVersion; }
    public void setExpectedVersion(Long expectedVersion) { this.expectedVersion = expectedVersion; }
    public String getAttachmentType() { return attachmentType; }
    public void setAttachmentType(String attachmentType) { this.attachmentType = attachmentType; }
    public Boolean getKickoffAnalysis() { return kickoffAnalysis; }
    public void setKickoffAnalysis(Boolean kickoffAnalysis) { this.kickoffAnalysis = kickoffAnalysis; }
    public MultipartFile getFile() { return file; }
    public void setFile(MultipartFile file) { this.file = file; }
}
