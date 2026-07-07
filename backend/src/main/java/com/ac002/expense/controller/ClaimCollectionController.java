package com.ac002.expense.controller;

import com.ac002.expense.dto.ClaimQueueItemResponse;
import com.ac002.expense.dto.ClaimViewResponse;
import com.ac002.expense.security.UserContext;
import com.ac002.expense.security.UserContextProvider;
import com.ac002.expense.service.ClaimWorkflowService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/claims")
public class ClaimCollectionController {
    private final ClaimWorkflowService claimWorkflowService;
    private final UserContextProvider userContextProvider;

    public ClaimCollectionController(ClaimWorkflowService claimWorkflowService,
                                       UserContextProvider userContextProvider) {
        this.claimWorkflowService = claimWorkflowService;
        this.userContextProvider = userContextProvider;
    }

    @GetMapping
    public List<ClaimQueueItemResponse> listMyClaims() {
        UserContext user = userContextProvider.requireCurrentUser();
        return claimWorkflowService.listMyClaims(user);
    }

    @PostMapping
    public ClaimViewResponse createClaim() {
        UserContext user = userContextProvider.requireCurrentUser();
        return claimWorkflowService.createClaim(user);
    }
}
