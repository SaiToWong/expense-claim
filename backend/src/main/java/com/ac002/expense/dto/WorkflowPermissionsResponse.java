package com.ac002.expense.dto;

public record WorkflowPermissionsResponse(
        boolean applicantEditable,
        boolean attachmentsEditable,
        boolean suggestionsApplicable,
        boolean approverActionable,
        boolean accountsEditable,
        boolean completedLocked
) {}
