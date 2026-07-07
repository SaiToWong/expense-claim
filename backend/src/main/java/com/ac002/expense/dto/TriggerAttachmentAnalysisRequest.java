package com.ac002.expense.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record TriggerAttachmentAnalysisRequest(Long expectedVersion, @NotEmpty List<Long> attachmentIds) {}
