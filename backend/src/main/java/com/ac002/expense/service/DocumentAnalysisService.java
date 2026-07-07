package com.ac002.expense.service;

import java.util.Collection;
import java.util.Map;

public interface DocumentAnalysisService {
    Map<String, Object> analyze(Long claimId, Collection<Long> attachmentIds, String actor);
}
