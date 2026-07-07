package com.ac002.expense.dto;

import java.util.List;

public record ValidationSummary(boolean hasErrors, List<String> errors, List<String> warnings) {}
