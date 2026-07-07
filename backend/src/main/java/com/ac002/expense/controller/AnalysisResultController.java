package com.ac002.expense.controller;

import com.ac002.expense.dto.AnalysisRunResponse;
import com.ac002.expense.dto.FieldSuggestionsResponse;
import com.ac002.expense.service.AnalysisQueryService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/claims/{claimId}")
public class AnalysisResultController {
    private final AnalysisQueryService analysisQueryService;

    public AnalysisResultController(AnalysisQueryService analysisQueryService) {
        this.analysisQueryService = analysisQueryService;
    }

    @GetMapping("/analysis-runs/latest")
    public AnalysisRunResponse latestRun(@PathVariable Long claimId) {
        return analysisQueryService.latestRun(claimId);
    }

    @GetMapping("/field-suggestions")
    public FieldSuggestionsResponse latestSuggestions(@PathVariable Long claimId) {
        return analysisQueryService.latestSuggestions(claimId);
    }
}
