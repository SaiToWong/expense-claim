package com.ac002.expense.controller;

import com.ac002.expense.dto.*;
import com.ac002.expense.security.UserContext;
import com.ac002.expense.security.UserContextProvider;
import com.ac002.expense.service.ReviewWorkflowService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/approver/claims")
public class ApproverController {
    private final ReviewWorkflowService reviewWorkflowService;
    private final UserContextProvider userContextProvider;

    public ApproverController(ReviewWorkflowService reviewWorkflowService,
                              UserContextProvider userContextProvider) {
        this.reviewWorkflowService = reviewWorkflowService;
        this.userContextProvider = userContextProvider;
    }

    @GetMapping
    public List<ClaimQueueItemResponse> listQueue() {
        UserContext user = userContextProvider.requireCurrentUser();
        return reviewWorkflowService.listApproverQueue(user);
    }

    @GetMapping("/{claimId}")
    public ApproverClaimDetailResponse detail(@PathVariable Long claimId) {
        UserContext user = userContextProvider.requireCurrentUser();
        return reviewWorkflowService.getApproverClaim(claimId, user);
    }

    @PostMapping("/{claimId}/approve")
    public ApproveClaimResponse approve(@PathVariable Long claimId,
                                        @RequestBody(required = false) ApproveClaimRequest request) {
        UserContext user = userContextProvider.requireCurrentUser();
        return reviewWorkflowService.approve(
                claimId,
                request == null ? new ApproveClaimRequest(null, null) : request,
                user);
    }

    @PostMapping("/{claimId}/return")
    public ReturnClaimResponse returnClaim(@PathVariable Long claimId,
                                           @Valid @RequestBody ReturnClaimRequest request) {
        UserContext user = userContextProvider.requireCurrentUser();
        return reviewWorkflowService.returnClaim(claimId, request, user);
    }
}
