package com.ac002.expense.controller;

import com.ac002.expense.dto.*;
import com.ac002.expense.security.UserContext;
import com.ac002.expense.security.UserContextProvider;
import com.ac002.expense.service.ReviewWorkflowService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts/claims")
public class AccountsController {
    private final ReviewWorkflowService reviewWorkflowService;
    private final UserContextProvider userContextProvider;

    public AccountsController(ReviewWorkflowService reviewWorkflowService,
                              UserContextProvider userContextProvider) {
        this.reviewWorkflowService = reviewWorkflowService;
        this.userContextProvider = userContextProvider;
    }

    @GetMapping
    public List<ClaimQueueItemResponse> listQueue() {
        UserContext user = userContextProvider.requireCurrentUser();
        return reviewWorkflowService.listAccountsQueue(user);
    }

    @GetMapping("/{claimId}")
    public AccountsClaimDetailResponse detail(@PathVariable Long claimId) {
        UserContext user = userContextProvider.requireCurrentUser();
        return reviewWorkflowService.getAccountsClaim(claimId, user);
    }

    @PutMapping("/{claimId}/voucher")
    public SaveVoucherResponse saveVoucher(@PathVariable Long claimId,
                                           @RequestBody(required = false) SaveVoucherRequest request) {
        UserContext user = userContextProvider.requireCurrentUser();
        return reviewWorkflowService.saveVoucher(
                claimId,
                request == null ? new SaveVoucherRequest(null, null, null) : request,
                user);
    }

    @PostMapping("/{claimId}/complete")
    public CompleteClaimResponse complete(@PathVariable Long claimId,
                                          @RequestBody(required = false) CompleteClaimRequest request) {
        UserContext user = userContextProvider.requireCurrentUser();
        return reviewWorkflowService.complete(
                claimId,
                request == null ? new CompleteClaimRequest(null) : request,
                user);
    }
}
