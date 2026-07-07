package com.ac002.expense.controller;

import com.ac002.expense.dto.AnalysisTaskResponse;
import com.ac002.expense.service.AnalysisTaskService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analysis-tasks")
public class AnalysisTaskController {
    private final AnalysisTaskService analysisTaskService;

    public AnalysisTaskController(AnalysisTaskService analysisTaskService) {
        this.analysisTaskService = analysisTaskService;
    }

    @GetMapping("/{taskId}")
    public AnalysisTaskResponse getTask(@PathVariable Long taskId) {
        return analysisTaskService.getTask(taskId);
    }
}
