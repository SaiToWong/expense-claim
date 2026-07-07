package com.ac002.expense.dto;

import java.time.OffsetDateTime;

public record AttachmentItemResponse(Long attachmentId, Long claimId, String attachmentType, String fileName, String contentType, Long fileSize, Integer pageCount, String uploadedBy, OffsetDateTime uploadedAt) {}
