package com.ac002.expense.controller;

import com.ac002.expense.dto.*;
import com.ac002.expense.security.UserContext;
import com.ac002.expense.security.UserContextProvider;
import com.ac002.expense.service.ClaimWorkflowService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/claims/{claimId}")
public class ClaimController {
    private final ClaimWorkflowService claimWorkflowService;
    private final UserContextProvider userContextProvider;

    public ClaimController(ClaimWorkflowService claimWorkflowService,
                           UserContextProvider userContextProvider) {
        this.claimWorkflowService = claimWorkflowService;
        this.userContextProvider = userContextProvider;
    }

    @GetMapping
    public ClaimViewResponse getClaim(@PathVariable Long claimId) {
        UserContext user = userContextProvider.requireCurrentUser();
        return claimWorkflowService.getClaim(claimId, user);
    }

    @PutMapping("/draft")
    public SaveDraftResponse saveDraft(@PathVariable Long claimId, @Valid @RequestBody SaveDraftRequest request) {
        UserContext user = userContextProvider.requireCurrentUser();
        return claimWorkflowService.saveDraft(claimId, request, user);
    }

    @PostMapping("/suggestions/apply")
    public ApplySuggestionsResponse applySuggestions(@PathVariable Long claimId,
                                                     @Valid @RequestBody ApplySuggestionsRequest request) {
        UserContext user = userContextProvider.requireCurrentUser();
        return claimWorkflowService.applySuggestions(claimId, request, user);
    }

    @PostMapping("/submit")
    public SubmitClaimResponse submit(@PathVariable Long claimId,
                                      @RequestBody(required = false) SubmitClaimRequest request) {
        UserContext user = userContextProvider.requireCurrentUser();
        return claimWorkflowService.submitClaim(
                claimId,
                request == null ? new SubmitClaimRequest(null) : request,
                user);
    }
}
